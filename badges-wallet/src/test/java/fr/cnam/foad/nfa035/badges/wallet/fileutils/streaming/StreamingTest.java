package fr.cnam.foad.nfa035.badges.wallet.fileutils.streaming;

import fr.cnam.foad.nfa035.badges.core.streaming.media.impl.ImageByteArrayFrame;
import fr.cnam.foad.nfa035.badges.core.streaming.serializer.ImageStreamingDeserializer;
import fr.cnam.foad.nfa035.badges.core.streaming.serializer.ImageStreamingSerializer;
import fr.cnam.foad.nfa035.badges.core.streaming.serializer.impl.ImageDeserializerBase64StreamingImpl;
import fr.cnam.foad.nfa035.badges.core.streaming.serializer.impl.ImageSerializerBase64StreamingImpl;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Custom unit test class for streaming Base64 image serialization and deserialization
 * backed by an in-memory frame (ImageByteArrayFrame).
 *
 * Unlike file-based DAOs, streaming here encodes and decodes image data through
 * stream/frame abstractions in memory, then writes a sample output image for manual check.
 *
 * ============================================================================
 * IMPORTANT - FILES CREATED OR READ DURING TEST EXECUTION:
 * 1. Newly created on disk (left behind unless cleaned up):
 *    - petite_image_extraite.png : Written in the working/module root directory
 *      (NOT inside src/test/resources/) so a student can manually open and view it.
 * 2. Read-only input (NOT modified by this test):
 *    - src/test/resources/petite_image_2.png
 * ============================================================================
 */
public class StreamingTest {

    // Log4j2 logger used to print encoded Base64 output, status messages, and errors
    private static final Logger LOG = LogManager.getLogger(StreamingTest.class);

    // Base folder inside src/test/resources containing sample test images
    private static final String RESOURCES_PATH = "src/test/resources/";

    /**
     * Standard streaming test verifying:
     * 1) Streaming Base64 serialization of petite_image_2.png into ImageByteArrayFrame.
     * 2) Streaming Base64 deserialization back into a byte array.
     * 3) Automatic byte-for-byte comparison with the original image.
     * 4) Manual inspection file saved as petite_image_extraite.png.
     *
     * Student notes from original exercise:
     * - Prefer JUnit assertions over JDK assertions.
     * - Split into separate @Test methods rather than keeping everything in one method.
     * - Use pre-test / post-test lifecycle hooks (@BeforeEach / @AfterEach) when needed.
     */
    @Test
    public void allTests() {
        try {
            File image = new File(RESOURCES_PATH + "petite_image_2.png");
            ImageByteArrayFrame media = new ImageByteArrayFrame(new ByteArrayOutputStream());

            // Serialization: stream petite_image_2.png into the Base64 streaming serializer
            ImageStreamingSerializer serializer = new ImageSerializerBase64StreamingImpl();
            serializer.serialize(image, media);

            String encodedImage = media.getEncodedImageOutput().toString();
            // LOG OUTPUT: Prints the full Base64-encoded string followed by a blank line
            LOG.info(encodedImage + "\n");

            // Deserialization: stream encoded data from media into a memory output stream
            ByteArrayOutputStream deserializationOutput = new ByteArrayOutputStream();
            ImageStreamingDeserializer deserializer = new ImageDeserializerBase64StreamingImpl(deserializationOutput);

            deserializer.deserialize(media);
            byte[] deserializedImage = ((ByteArrayOutputStream) deserializer.getSourceOutputStream()).toByteArray();

            // Verification:
            // 1/ Automatic check: compare decoded bytes byte-for-byte against original file
            byte[] originImage = Files.readAllBytes(image.toPath());
            assertArrayEquals(originImage, deserializedImage);
            // LOG OUTPUT: Confirms that streaming serialization and deserialization is reversible
            LOG.info("This serialization is reversible :)");

            // 2/ Manual check: write decoded bytes to petite_image_extraite.png in working directory
            File extractedImage = new File("petite_image_extraite.png");
            // CREATES / OVERWRITES FILE ON DISK: Writes extracted image to ./petite_image_extraite.png
            new FileOutputStream(extractedImage).write(deserializedImage);
            // LOG OUTPUT: Prints an INFO message reminding the student to inspect the extracted image
            LOG.info("I can verify this myself by opening my file browser and opening the extracted image in this test's directory");

        } catch (IOException e) {
            // LOG OUTPUT: Logs any IOException and fails the test
            LOG.error(e);
            fail();
        }
    }

}
/*
 * ============================================================================
 * IMPORTANT SUMMARY FOR STUDENTS:
 * - This test creates ./petite_image_extraite.png in the test working/module
 *   directory (not in src/test/resources/), overwriting it if it already exists.
 * - Delete petite_image_extraite.png after manual inspection if you want a
 *   clean working tree.
 * ============================================================================
 */