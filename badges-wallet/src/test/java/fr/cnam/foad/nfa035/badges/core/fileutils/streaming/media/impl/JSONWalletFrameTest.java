package fr.cnam.foad.nfa035.badges.core.fileutils.streaming.media.impl;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.cnam.foad.nfa035.badges.core.streaming.media.impl.json.JSONWalletFrame;
import fr.cnam.foad.nfa035.badges.wallet.model.DigitalBadge;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit test class for JSONWalletFrame (which acts as a data-access / streaming wrapper
 * around a JSON file storing digital badges).
 *
 * A unit test verifies small pieces of behavior in isolation so we can be confident
 * the code works as expected and catch regressions early.
 *
 * ============================================================================
 * IMPORTANT - FILES MODIFIED DURING TEST EXECUTION:
 * 1. Modified / overwritten:
 *    - src/test/resources/wallet.json : Deleted and recreated empty before every test
 *      in init(), then written with the initial ("amorce") JSON line by
 *      testGetEncodedImageOutputWhenDatabaseIsEmpty().
 * 2. Read-only input (NOT modified by these tests):
 *    - src/test/resources/db_wallet.json
 * ============================================================================
 */
public class JSONWalletFrameTest {

    // Log4j2 logger used to print readable progress and debug messages during test runs
    private static final Logger LOG = LogManager.getLogger(JSONWalletFrameTest.class);

    // Base folder inside src/test/resources where sample test files live
    private static final String RESOURCES_PATH = "src/test/resources/";

    // File used as a fresh/empty test "database" (JSON file) before running a test
    private static final File walletDatabase = new File(RESOURCES_PATH + "wallet.json");

    /**
     * Runs automatically before EACH @Test method in this class.
     * Deleting and recreating wallet.json guarantees every test starts with a clean,
     * empty file instead of leftover data from an earlier run.
     *
     * @throws IOException if file deletion or creation fails on the filesystem
     */
    @BeforeEach
    public void init() throws IOException {
        // LOG OUTPUT: Prints an INFO message showing the full path of wallet.json being reset
        LOG.info("Resetting test wallet database file: {}", walletDatabase.getAbsolutePath());
        if (walletDatabase.exists()) {
            // MODIFIES FILE ON DISK: Deletes existing wallet.json and creates a fresh empty one
            boolean deleted = walletDatabase.delete();
            // Remove old test data so it cannot interfere with the next test
            boolean created = walletDatabase.createNewFile();
            // Create a brand-new empty file at the same path
            // LOG OUTPUT: Prints a DEBUG message confirming whether deletion and creation succeeded
            LOG.debug("Existing wallet file deleted: {}, new file created: {}", deleted, created);
        }
    }

    /**
     * Tests what happens when getEncodedImageOutput() is called on an EMPTY database file.
     * Expected behavior: the wallet writes a starter ("amorce") JSON record with default
     * metadata (badgeId = 1, walletPosition = 0, imageSize = -1) and null payload.
     */
    @Test
    public void testGetEncodedImageOutputWhenDatabaseIsEmpty() throws IOException {
        // LOG OUTPUT: Marks the start of testGetEncodedImageOutputWhenDatabaseIsEmpty
        LOG.info("Starting testGetEncodedImageOutputWhenDatabaseIsEmpty");

        // Try-with-resources automatically closes RandomAccessFile and BufferedReader
        // when the block finishes, preventing file locks or resource leaks.
        // "rw" mode opens the file for both reading and writing.
        try (RandomAccessFile directFile = new RandomAccessFile(walletDatabase, "rw");
             BufferedReader reader = new BufferedReader(new FileReader(walletDatabase))) {

            // Create the wallet frame backed by our empty test file and trigger processing
            JSONWalletFrame wallet = new JSONWalletFrame(directFile);
            // MODIFIES FILE ON DISK: Writes the initial starter JSON record into wallet.json
            wallet.getEncodedImageOutput();

            // Configure Jackson ObjectMapper to convert JSON text into Java objects.
            // AUTO_CLOSE_TARGET is disabled so Jackson does not prematurely close the underlying stream.
            JsonFactory jsonFactory = new JsonFactory();
            jsonFactory.configure(JsonGenerator.Feature.AUTO_CLOSE_TARGET, false);
            ObjectMapper objectMapper = new ObjectMapper(jsonFactory);

            // Expected initial JSON line written to an empty wallet file
            String targetAmorceJson = "[{\"badge\":{\"metadata\":{\"badgeId\":1,\"walletPosition\":0,\"imageSize\":-1}}},{\"payload\":null}]";

            // Extract the JSON object right after "badge": and before ,"payload",
            // then deserialize it into a DigitalBadge Java object for comparison.
            DigitalBadge targetAmorce = objectMapper.readValue(
                    targetAmorceJson.split(",\\{\"payload")[0].split(".*badge\":")[1],
                    DigitalBadge.class
            );
            // LOG OUTPUT: Prints a DEBUG message with the parsed expected DigitalBadge object
            LOG.debug("Parsed expected initial DigitalBadge: {}", targetAmorce);

            // Read the first line that was actually written to wallet.json
            String actualAmorceJson = reader.readLine();
            // LOG OUTPUT: Prints a DEBUG message with the raw JSON line read back from wallet.json
            LOG.debug("Read actual JSON line from wallet file: {}", actualAmorceJson);

            // Extract and deserialize the actual badge object from the file's JSON line
            DigitalBadge actualAmorce = objectMapper.readValue(
                    actualAmorceJson.split(",\\{\"payload")[0].split(".*badge\":")[1],
                    DigitalBadge.class
            );
            // LOG OUTPUT: Prints a DEBUG message with the parsed actual DigitalBadge object
            LOG.debug("Parsed actual DigitalBadge: {}", actualAmorce);

            // Check that the actual badge read from the file matches the expected initial badge.
            // This relies on DigitalBadge implementing equals(...) properly.
            assertEquals(targetAmorce, actualAmorce);
            // LOG OUTPUT: Marks successful completion of testGetEncodedImageOutputWhenDatabaseIsEmpty
            LOG.info("Finished testGetEncodedImageOutputWhenDatabaseIsEmpty successfully");
        }
    }

    /**
     * Tests reading a pre-populated sample database file (db_wallet.json) and verifies
     * that getNumberOfLines() reports the expected number of lines (3).
     */
    @Test
    public void testGetEncodedImageOutput() throws IOException {
        String dbFilePath = RESOURCES_PATH + "db_wallet.json";
        // LOG OUTPUT: Marks the start of testGetEncodedImageOutput and prints db_wallet.json path
        LOG.info("Starting testGetEncodedImageOutput with database file: {}", dbFilePath);

        // Open the existing sample database file in read/write mode
        try (RandomAccessFile directFile = new RandomAccessFile(dbFilePath, "rw")) {
            JSONWalletFrame wallet = new JSONWalletFrame(directFile);
            wallet.getEncodedImageOutput();

            // getNumberOfLines() returns a long, so we store it in a long variable
            long lineCount = wallet.getNumberOfLines();
            // LOG OUTPUT: Prints a DEBUG message with the counted number of lines
            LOG.debug("Number of lines in wallet frame: {}", lineCount);

            // Assert that 3 lines were counted in db_wallet.json
            assertEquals(3, lineCount);
            // LOG OUTPUT: Marks successful completion of testGetEncodedImageOutput
            LOG.info("Finished testGetEncodedImageOutput successfully");
        }
    }

}
/*
 * ============================================================================
 * IMPORTANT SUMMARY FOR STUDENTS:
 * - Console/log output comes from LOG.info(...) and LOG.debug(...) calls via Log4j2.
 * - wallet.json is reset in init() and written to during
 *   testGetEncodedImageOutputWhenDatabaseIsEmpty(), so check git status if you
 *   want to restore it before committing changes.
 * ============================================================================
 */