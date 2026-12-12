package fr.cnam.foad.nfa035.badges.wallet.dao;

import fr.cnam.foad.nfa035.badges.core.simpleaccess.ImageSerializer;
import fr.cnam.foad.nfa035.badges.core.simpleaccess.ImageSerializerBase64Impl;
import fr.cnam.foad.nfa035.badges.wallet.dao.impl.MultiBadgeWalletDAOImpl;
import fr.cnam.foad.nfa035.badges.wallet.dao.impl.SingleBadgeWalletDAOImpl;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test class for the Digital Badges Wallet DAO implementations.
 *
 * A DAO (Data Access Object) handles reading and writing badge data to storage files.
 * Here we test both:
 * - MultiBadgeWalletDAOImpl: stores multiple badges (ID;sizeInBytes;base64Data) in a CSV-like file.
 * - SingleBadgeWalletDAOImpl: stores a single badge in a file.
 *
 * ============================================================================
 * IMPORTANT - FILES MODIFIED OR CREATED DURING TEST EXECUTION:
 * 1. Modified / overwritten:
 *    - src/test/resources/wallet.csv : Deleted and recreated empty before every test
 *      in init(), then written to by testAddBadgeOnDatabase() and testAddBadge().
 * 2. Newly created on disk (left behind unless cleaned up):
 *    - src/test/resources/petite_image_extraite.png (created by testGetBadge())
 *    - src/test/resources/petite_image_ext.png (created by testGetBadgeFromDatabase())
 *    - src/test/resources/petite_image_2_ext.png (created by testGetBadgeFromDatabase())
 *    - src/test/resources/superman_ext.jpg (created by testGetBadgeFromDatabase())
 * 3. Read-only inputs (NOT modified by these tests):
 *    - src/test/resources/db_wallet.csv
 *    - src/test/resources/wallet_full.csv
 *    - src/test/resources/petite_image.png
 *    - src/test/resources/petite_image_2.png
 *    - src/test/resources/superman.jpg
 * ============================================================================
 */
public class BadgeWalletDAOTest {

    // Log4j2 logger to print clear execution and error messages during test runs
    private static final Logger LOG = LogManager.getLogger(BadgeWalletDAOTest.class);

    // Folder in test resources containing sample images and test CSV files
    private static final String RESOURCES_PATH = "src/test/resources/";

    // Writable test CSV file reset before each test method
    private static final File walletDatabase = new File(RESOURCES_PATH + "wallet.csv");

    /**
     * Runs before every @Test method to ensure wallet.csv starts clean and empty,
     * avoiding leftover lines from previous test runs.
     *
     * @throws IOException if deleting or recreating the test file fails
     */
    @BeforeEach
    public void init() throws IOException {
        // LOG OUTPUT: Prints an INFO message showing the full path of wallet.csv being reset
        LOG.info("Resetting wallet test database file: {}", walletDatabase.getAbsolutePath());
        if (walletDatabase.exists()) {
            // MODIFIES FILE ON DISK: Deletes existing wallet.csv and creates a fresh empty one
            boolean deleted = walletDatabase.delete();
            boolean created = walletDatabase.createNewFile();
            // LOG OUTPUT: Prints a DEBUG message confirming whether deletion and creation succeeded
            LOG.debug("Existing wallet.csv deleted: {}, new file created: {}", deleted, created);
        }
    }

    /**
     * Tests adding three badges sequentially into a multi-badge wallet file.
     * Each line is expected to contain: <badgeNumber>;<fileSizeInBytes>;<base64EncodedImage>.
     */
    @Test
    public void testAddBadgeOnDatabase() {
        // LOG OUTPUT: Marks the start of testAddBadgeOnDatabase in the console/log
        LOG.info("Starting testAddBadgeOnDatabase");

        try {
            // Create a multi-badge DAO backed by our clean wallet.csv file
            BadgeWalletDAO dao = new MultiBadgeWalletDAOImpl(RESOURCES_PATH + "wallet.csv");

            // --- 1st Badge ---
            File image = new File(RESOURCES_PATH + "petite_image.png");
            // MODIFIES FILE ON DISK: Appends serialized badge #1 to wallet.csv
            dao.addBadge(image);
            // LOG OUTPUT: Prints a DEBUG message with the first badge's source filename
            LOG.debug("Added first badge from file: {}", image.getName());

            // Read the first line written to wallet.csv
            BufferedReader reader = new BufferedReader(new FileReader(walletDatabase));
            String serializedImage = reader.readLine();
            // LOG OUTPUT: Prints an INFO message containing the full serialized first line from wallet.csv
            LOG.info("The badge-wallet now contains this serialized image:\n{}", serializedImage);

            // Serialize the original image using Base64 so we can compare against stored data
            ImageSerializer<String,byte[]> serializer = new ImageSerializerBase64Impl();
            String encodedImage = (String) serializer.serialize(image);

            // Strip newline characters before splitting CSV fields by ';'
            serializedImage = serializedImage.replaceAll("\n", "").replaceAll("\r", "");
            String[] data = serializedImage.split(";");

            // Verify badge index (1), original byte size, and Base64 image payload
            assertEquals(1, Integer.parseInt(data[0]));
            assertEquals(Files.size(image.toPath()), Long.parseLong(data[1]));
            assertEquals(encodedImage, data[2]);
            // LOG OUTPUT: Prints a DEBUG message confirming badge 1's parsed ID and byte size
            LOG.debug("Verified badge 1 fields (id={}, size={})", data[0], data[1]);

            // --- 2nd Badge ---
            File image2 = new File(RESOURCES_PATH + "petite_image_2.png");
            // MODIFIES FILE ON DISK: Appends serialized badge #2 to wallet.csv
            dao.addBadge(image2);
            // LOG OUTPUT: Prints a DEBUG message with the second badge's source filename
            LOG.debug("Added second badge from file: {}", image2.getName());

            String serializedImage2 = reader.readLine();
            String encodedImage2 = (String) serializer.serialize(image2);
            serializedImage2 = serializedImage2.replaceAll("\n", "").replaceAll("\r", "");
            String[] data2 = serializedImage2.split(";");

            // --- 3rd Badge ---
            File image3 = new File(RESOURCES_PATH + "superman.jpg");
            // MODIFIES FILE ON DISK: Appends serialized badge #3 to wallet.csv
            dao.addBadge(image3);
            // LOG OUTPUT: Prints a DEBUG message with the third badge's source filename
            LOG.debug("Added third badge from file: {}", image3.getName());

            String serializedImage3 = reader.readLine();
            String encodedImage3 = (String) serializer.serialize(image3);
            serializedImage3 = serializedImage3.replaceAll("\n", "").replaceAll("\r", "");
            String[] data3 = serializedImage3.split(";");

            // Verify badge 2 fields
            assertEquals(2, Integer.parseInt(data2[0]));
            assertEquals(Files.size(image2.toPath()), Long.parseLong(data2[1]));
            assertEquals(encodedImage2, data2[2]);
            // LOG OUTPUT: Prints a DEBUG message confirming badge 2's parsed ID and byte size
            LOG.debug("Verified badge 2 fields (id={}, size={})", data2[0], data2[1]);

            // Verify badge 3 fields
            assertEquals(3, Integer.parseInt(data3[0]));
            assertEquals(Files.size(image3.toPath()), Long.parseLong(data3[1]));
            assertEquals(encodedImage3, data3[2]);
            // LOG OUTPUT: Prints a DEBUG message confirming badge 3's parsed ID and byte size
            LOG.debug("Verified badge 3 fields (id={}, size={})", data3[0], data3[1]);

            reader.close();
            // LOG OUTPUT: Marks successful completion of testAddBadgeOnDatabase
            LOG.info("Finished testAddBadgeOnDatabase successfully");

        } catch (Exception e) {
            // LOG OUTPUT: Prints an ERROR message with exception stack trace if any assertion or I/O fails
            LOG.error("Test failed! ", e);
            fail();
        }
    }

    /**
     * Tests reading badges sequentially from an existing multi-badge database file (db_wallet.csv)
     * and writing each extracted badge to a new output file.
     * Then checks that the extracted bytes match the original source images byte-for-byte.
     */
    @Test
    public void testGetBadgeFromDatabase() {
        // LOG OUTPUT: Marks the start of testGetBadgeFromDatabase
        LOG.info("Starting testGetBadgeFromDatabase");

        try {
            BadgeWalletDAO dao = new MultiBadgeWalletDAOImpl(RESOURCES_PATH + "db_wallet.csv");

            // Original source images (expected output)
            File originImage1 = new File(RESOURCES_PATH + "petite_image.png");
            File originImage2 = new File(RESOURCES_PATH + "petite_image_2.png");
            File originImage3 = new File(RESOURCES_PATH + "superman.jpg");

            // Destination files where extracted badges will be written
            File extractedImage1 = new File(RESOURCES_PATH + "petite_image_ext.png");
            File extractedImage2 = new File(RESOURCES_PATH + "petite_image_2_ext.png");
            File extractedImage3 = new File(RESOURCES_PATH + "superman_ext.jpg");

            // CREATES / OVERWRITES FILES ON DISK: Writes extracted badges 1, 2, and 3 to *_ext.* files
            OutputStream fileBadgeStream1 = new FileOutputStream(extractedImage1);
            dao.getBadge(fileBadgeStream1);
            OutputStream fileBadgeStream2 = new FileOutputStream(extractedImage2);
            dao.getBadge(fileBadgeStream2);
            OutputStream fileBadgeStream3 = new FileOutputStream(extractedImage3);
            dao.getBadge(fileBadgeStream3);

            // Compare raw bytes of original vs. extracted files for all three badges
            assertArrayEquals(Files.readAllBytes(originImage1.toPath()), Files.readAllBytes(extractedImage1.toPath()));
            // LOG OUTPUT: Prints INFO confirmation after badge 1 byte comparison passes
            LOG.info("Badge 1 retrieved successfully");

            assertArrayEquals(Files.readAllBytes(originImage2.toPath()), Files.readAllBytes(extractedImage2.toPath()));
            // LOG OUTPUT: Prints INFO confirmation after badge 2 byte comparison passes
            LOG.info("Badge 2 retrieved successfully");

            assertArrayEquals(Files.readAllBytes(originImage3.toPath()), Files.readAllBytes(extractedImage3.toPath()));
            // LOG OUTPUT: Prints INFO confirmation after badge 3 byte comparison passes
            LOG.info("Badge 3 retrieved successfully");

            // LOG OUTPUT: Marks successful completion of testGetBadgeFromDatabase
            LOG.info("Finished testGetBadgeFromDatabase successfully");

        } catch (Exception e) {
            // LOG OUTPUT: Prints an ERROR message with exception stack trace if any step fails
            LOG.error("Test failed! ", e);
            fail();
        }
    }

    /**
     * Tests adding a single badge using SingleBadgeWalletDAOImpl and verifies that the
     * file content equals the Base64-encoded representation of the image.
     */
    @Test
    public void testAddBadge() {
        // LOG OUTPUT: Marks the start of testAddBadge
        LOG.info("Starting testAddBadge");

        try {
            File image = new File(RESOURCES_PATH + "petite_image.png");
            SingleBadgeWalletDAOImpl dao = new SingleBadgeWalletDAOImpl(RESOURCES_PATH + "wallet.csv");
            // MODIFIES FILE ON DISK: Writes the Base64 string of petite_image.png into wallet.csv
            dao.addBadge(image);
            // LOG OUTPUT: Prints a DEBUG message with the added image filename
            LOG.debug("Added single badge from file: {}", image.getName());

            // Read the entire wallet.csv content back into a String
            String serializedImage = new String(Files.readAllBytes(walletDatabase.toPath()));
            // LOG OUTPUT: Prints an INFO message showing the full Base64 content written to wallet.csv
            LOG.info("The badge-wallet now contains this serialized image:\n{}", serializedImage);

            // Compute expected Base64 output directly with ImageSerializerBase64Impl
			//ImageSerializer serializer = new ImageSerializerBase64Impl();
            //String encodedImage = (String) serializer.serialize(image);
            ImageSerializer<String, byte[]> serializer = new ImageSerializerBase64Impl();
            String encodedImage = serializer.serialize(image);

            // Remove line breaks before comparing strings
            serializedImage = serializedImage.replaceAll("\n", "").replaceAll("\r", "");

            assertEquals(serializedImage, encodedImage);
            // LOG OUTPUT: Marks successful completion of testAddBadge
            LOG.info("Finished testAddBadge successfully");

        } catch (Exception e) {
            // LOG OUTPUT: Prints an ERROR message with exception stack trace if any step fails
            LOG.error("Test failed! ", e);
            fail();
        }
    }

    /**
     * Tests retrieving a badge from a pre-populated single-badge file (wallet_full.csv)
     * in two ways:
     * 1) Into an in-memory ByteArrayOutputStream.
     * 2) Into a file via FileOutputStream.
     */
    @Test
    public void testGetBadge() {
        // LOG OUTPUT: Marks the start of testGetBadge
        LOG.info("Starting testGetBadge");

        try {
            SingleBadgeWalletDAOImpl dao = new SingleBadgeWalletDAOImpl(RESOURCES_PATH + "wallet_full.csv");
            File extractedImage = new File(RESOURCES_PATH + "petite_image_extraite.png");

            // Check 1: Read badge into memory (ByteArrayOutputStream)
            ByteArrayOutputStream memoryBadgeStream = new ByteArrayOutputStream();
            dao.getBadge(memoryBadgeStream);
            byte[] deserializedImage = memoryBadgeStream.toByteArray();
            // LOG OUTPUT: Prints a DEBUG message showing how many bytes were read into memory
            LOG.debug("Read {} bytes into memory stream", deserializedImage.length);

            // Load original image bytes as ground truth
            byte[] originImage = Files.readAllBytes(new File(RESOURCES_PATH + "petite_image.png").toPath());
            // Note: binary images should be compared as byte arrays, not UTF-8 strings,
            // because arbitrary bytes can corrupt character decoding.
            // assertEquals(new String(originImage, StandardCharsets.UTF_8), new String(deserializedImage, StandardCharsets.UTF_8));
            assertArrayEquals(originImage, deserializedImage);
            // LOG OUTPUT: Prints a DEBUG message confirming the in-memory bytes match the original image
            LOG.debug("Memory stream output matches original image bytes");

            // Check 2: Write badge to disk file
            // dao = new SingleBadgeWalletDAO(RESOURCES_PATH + "wallet_full.csv");
            // CREATES / OVERWRITES FILE ON DISK: Writes extracted image to petite_image_extraite.png
            OutputStream fileBadgeStream = new FileOutputStream(extractedImage);
            dao.getBadge(fileBadgeStream);
            // LOG OUTPUT: Prints a DEBUG message with the full path of the written output image
            LOG.debug("Wrote extracted badge to file: {}", extractedImage.getAbsolutePath());

            deserializedImage = Files.readAllBytes(new File(RESOURCES_PATH + "petite_image_extraite.png").toPath());
            assertArrayEquals(originImage, deserializedImage);
            // LOG OUTPUT: Prints an INFO message confirming the extracted file matches the original image
            LOG.info("Badge retrieved successfully");
            // LOG OUTPUT: Marks successful completion of testGetBadge
            LOG.info("Finished testGetBadge successfully");

        } catch (Exception e) {
            // LOG OUTPUT: Prints an ERROR message with exception stack trace if any step fails
            LOG.error("Test failed! ", e);
            fail();
        }
    }

}
/*
 * ============================================================================
 * IMPORTANT SUMMARY FOR STUDENTS:
 * - Console/log output comes from LOG.info(...), LOG.debug(...), and LOG.error(...)
 *   calls (configured via Log4j2).
 * - After running this test class, check src/test/resources/ if you want to
 *   clean up temporary output images (*_ext.* and petite_image_extraite.png) or
 *   revert changes made to wallet.csv.
 * ============================================================================
 */