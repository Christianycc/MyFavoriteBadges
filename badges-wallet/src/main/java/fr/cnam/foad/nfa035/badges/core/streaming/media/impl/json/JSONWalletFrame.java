package fr.cnam.foad.nfa035.badges.core.streaming.media.impl.json;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.cnam.foad.nfa035.badges.core.streaming.media.impl.WalletFrame;
import fr.cnam.foad.nfa035.badges.core.streaming.serializer.impl.db.MetadataDeserializerDatabaseImpl;
import fr.cnam.foad.nfa035.badges.wallet.model.DigitalBadge;
import fr.cnam.foad.nfa035.badges.wallet.model.DigitalBadgeMetadata;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.nio.charset.StandardCharsets;

/**
 * JSON-backed implementation of WalletFrame (streaming media frame over a file channel).
 *
 * It manages the initial/trailing "amorce" (starter/header) record inside a JSON-line
 * wallet file accessed via RandomAccessFile so new badges can be appended and existing
 * metadata (such as the total badge/line count) can be initialized on startup.
 *
 * IMPORTANT - FILE MODIFICATION BEHAVIOR:
 * - When getEncodedImageOutput() is called on an empty file (fileLength == 0), it writes
 *   the initial starter JSON record into the underlying RandomAccessFile channel.
 * - When the file is non-empty, it reads the last line and seeks the file pointer to the
 *   end of the file (file.seek(fileLength)) so subsequent writes append at the end.
 */
public class JSONWalletFrame extends WalletFrame {

    // Log4j2 logger used to trace JSON frame initialization and parsing details
    private static final Logger LOG = LogManager.getLogger(JSONWalletFrame.class);

    // Cached output stream wrapping the underlying file descriptor
    private FileOutputStream encodedImageOutput = null;

    /**
     * Basic constructor that passes the RandomAccessFile channel up to WalletFrame.
     *
     * @param walletDatabase random-access file channel used for reading/writing wallet data
     */
    public JSONWalletFrame(RandomAccessFile walletDatabase) {
        super(walletDatabase);
    }

    /**
     * Initializes the output stream for writing encoded badge data to the JSON wallet file.
     * - If the file is empty, writes a default starter ("amorce") JSON record with
     *   badgeId = 1, walletPosition = 0, and imageSize = -1.
     * - If the file already has content, reads the last line to extract the starter badge
     *   metadata, sets the number of existing badges/lines, and moves the file pointer
     *   to the end of the file for appending.
     *
     * @return the OutputStream used to write encoded image/badge data
     * @throws IOException if reading from or writing to the file channel fails
     */
    @Override
    public OutputStream getEncodedImageOutput() throws IOException {

        if (encodedImageOutput == null) {

            RandomAccessFile file = getChannel();
            // MODIFIES FILE ON DISK WHEN WRITING: Opens a FileOutputStream on the channel's file descriptor
            this.encodedImageOutput = new FileOutputStream(file.getFD());
            PrintWriter writer = new PrintWriter(encodedImageOutput, true, StandardCharsets.UTF_8);

            long fileLength = file.length();
            JsonFactory jsonFactory = new JsonFactory();
            // Keep underlying stream open so Jackson does not close the shared file descriptor prematurely
            jsonFactory.configure(JsonGenerator.Feature.AUTO_CLOSE_TARGET, false);
            ObjectMapper objectMapper = new ObjectMapper(jsonFactory);
            DigitalBadge amorce;

            if (fileLength == 0) {
                // MODIFIES FILE ON DISK: Writes the initial starter ("amorce") record to an empty file
                amorce = new DigitalBadge(null, null, null, new DigitalBadgeMetadata(1, 0, -1), null);
                writer.printf("[{\"badge\":");
                objectMapper.writeValue(encodedImageOutput, amorce);
                writer.printf("},{\"payload\":null}]");
            } else {
                BufferedReader br = getEncodedImageReader(false);
                String lastLine = MetadataDeserializerDatabaseImpl.readLastLine(file);
                // LOG OUTPUT: Prints the raw last line read from the existing JSON wallet file
                LOG.debug("Last line of the file: {}", lastLine);

                // Extract the JSON fragment representing the "amorce" badge metadata
                String badgeAmorce = lastLine.split(",\\{\"payload")[0].split(".*badge\":")[1];
                // LOG OUTPUT: Prints the extracted "amorce" badge JSON fragment before deserialization
                LOG.debug("Amorce badge: {}", badgeAmorce);

                amorce = objectMapper.readValue(badgeAmorce, DigitalBadge.class);
                // Since badgeId starts at 1, (badgeId - 1) gives the count of already stored badges/lines
                this.setNumberOfLines(amorce.getMetadata().getBadgeId() - 1);
                // Move cursor to end of file so new entries are appended after existing content
                file.seek(fileLength);
            }

        }
        return encodedImageOutput;
    }

}