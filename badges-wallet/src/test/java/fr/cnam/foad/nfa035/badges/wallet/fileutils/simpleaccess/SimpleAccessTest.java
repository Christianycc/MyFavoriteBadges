package fr.cnam.foad.nfa035.badges.wallet.fileutils.simpleaccess;

import fr.cnam.foad.nfa035.badges.core.simpleaccess.ImageSerializer;
import fr.cnam.foad.nfa035.badges.core.simpleaccess.ImageSerializerBase64Impl;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Custom unit test class for simple Base64 image serialization and deserialization.
 *
 * Verifies that an image file can be encoded into a Base64 string and decoded back
 * into the exact same raw byte sequence (reversible serialization).
 *
 * ============================================================================
 * IMPORTANT - FILES CREATED OR READ DURING TEST EXECUTION:
 * 1. Newly created on disk (left behind unless cleaned up):
 *    - petite_image_extraite.png : Written in the working/module root directory
 *      (NOT inside src/test/resources/) so a student can manually open and inspect it.
 * 2. Read-only input (NOT modified by this test):
 *    - src/test/resources/petite_image.png
 * ============================================================================
 */
public class SimpleAccessTest {

    // Log4j2 logger used to display formatted Base64 output, status messages, and errors
    private static final Logger LOG = LogManager.getLogger(SimpleAccessTest.class);

    // Base path to the test resources folder
    private static final String RESOURCES_PATH = "src/test/resources/";

    /**
     * Standard unit test verifying:
     * 1) Serialization of petite_image.png into a Base64 String.
     * 2) Deserialization of that Base64 String back into a byte array.
     * 3) Automatic byte-for-byte assertion against the original file.
     * 4) Manual inspection output saved as petite_image_extraite.png.
     */
    @Test
    void testSimpleAccessToImageFile() {
        try {
            File image = new File(RESOURCES_PATH + "petite_image.png");
            ImageSerializer serializer = new ImageSerializerBase64Impl();

            // Serialization: convert image bytes into a Base64 encoded string
            String encodedImage = (String) serializer.serialize(image);
            // LOG OUTPUT: Prints the Base64 string wrapped at 76 characters per line (standard MIME width)
            LOG.info(splitDisplay(encodedImage, 76));

            // Deserialization: decode the Base64 string back into raw image bytes
            byte[] deserializedImage = (byte[]) serializer.deserialize(encodedImage);

            // Verifications:
            // 1/ Automatic check: compare decoded bytes with original file bytes
            assertArrayEquals(deserializedImage, Files.readAllBytes(image.toPath()));
            // LOG OUTPUT: Confirms that serialization + deserialization is lossless/reversible
            LOG.info("This serialization is reversible :)");

            // 2/ Manual check: write decoded bytes to a file in the current test working directory
            File extractedImage = new File("petite_image_extraite.png");
            // CREATES / OVERWRITES FILE ON DISK: Writes extracted image to ./petite_image_extraite.png
            new FileOutputStream(extractedImage).write(deserializedImage);
            // LOG OUTPUT: Prints an ERROR-level reminder pointing to the extracted image for manual viewing
            LOG.error("I can verify this myself by opening my file browser and opening the extracted image in this test's directory");

        } catch (IOException e) {
            // LOG OUTPUT: Logs any I/O exception and marks the test as failed
            LOG.error(e);
            fail();
        }
    }

    /**
     * Helper method that formats a long encoded string into lines of a fixed character
     * width (for example, 76 characters) with header and footer banners for readability.
     *
     * @param str   the full Base64 encoded string
     * @param chars maximum number of characters per line
     * @return formatted multi-line string ready for logging
     */
    private static String splitDisplay(String str, int chars) {
        StringBuffer strBuf = new StringBuffer();
        int i = 0;
        // Header banner inside the formatted log string
        strBuf.append("================== Base64 Encoded Image Display ==================\n");
        for (; i + chars < str.length(); ) {
            strBuf.append(str, i, i += chars);
            strBuf.append("\n");
        }
        // Append remaining trailing characters shorter than `chars`
        strBuf.append(str.substring(i));
        // Footer banner inside the formatted log string
        strBuf.append("\n================================== END =====================================\n");

        return strBuf.toString();
    }
}
/*
 * ============================================================================
 * IMPORTANT SUMMARY FOR STUDENTS:
 * - This test creates ./petite_image_extraite.png in the test execution/module
 *   directory (not in src/test/resources/), so you can open it manually with an
 *   image viewer or file manager.
 * - Remember to delete petite_image_extraite.png after manual inspection if you
 *   want to keep your working directory clean.
 * ============================================================================
 */