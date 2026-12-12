package fr.cnam.foad.nfa035.badges.wallet.dao;

import fr.cnam.foad.nfa035.badges.core.simpleaccess.ImageSerializer;
import fr.cnam.foad.nfa035.badges.core.simpleaccess.ImageSerializerBase64Impl;
import fr.cnam.foad.nfa035.badges.wallet.dao.impl.DirectAccessBadgeWalletDAOImpl;
import fr.cnam.foad.nfa035.badges.wallet.dao.impl.MultiBadgeWalletDAOImpl;
import fr.cnam.foad.nfa035.badges.wallet.model.DigitalBadge;
import fr.cnam.foad.nfa035.badges.wallet.model.DigitalBadgeMetadata;
import fr.cnam.foad.nfa035.badges.wallet.model.DigitalWallet;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.nio.file.Files;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test class for DirectAccessBadgeWalletDAOImpl (and sequential retrieval via MultiBadgeWalletDAOImpl).
 *
 * Direct-access DAO supports adding badges, removing/marking deleted badges, reading wallet metadata
 * (positions, sizes, deleted/dead line positions), and fetching badges directly by metadata.
 *
 * ============================================================================
 * IMPORTANT - FILES MODIFIED OR CREATED DURING TEST EXECUTION:
 * 1. Modified / overwritten:
 *    - src/test/resources/wallet.csv : Deleted and recreated empty before every test
 *      in init(), then written to by testAddBadgeOnDatabaseException(),
 *      testAddBadgeOnDatabase(), and testDeleteBadgeFromDatabase().
 * 2. Newly created on disk (left behind unless cleaned up):
 *    - src/test/resources/petite_image_ext.png (created by testGetBadgeFromDatabase()
 *      and testGetBadgeFromDatabaseByMetadata())
 *    - src/test/resources/petite_image_2_ext.png (same as above)
 *    - src/test/resources/superman_ext.jpg (same as above)
 * 3. Read-only inputs (NOT modified by these tests):
 *    - src/test/resources/db_wallet.csv
 *    - src/test/resources/db_wallet_indexed.csv
 *    - src/test/resources/db_wallet_deleted.csv
 *    - src/test/resources/petite_image.png
 *    - src/test/resources/petite_image_2.png
 *    - src/test/resources/superman.jpg
 * ============================================================================
 */
public class DirectAccessBadgeWalletDAOTest {

    // Log4j2 logger used to print step-by-step test progress, debug info, and errors
    private static final Logger LOG = LogManager.getLogger(DirectAccessBadgeWalletDAOTest.class);

    // Base folder inside src/test/resources containing sample CSV files and images
    private static final String RESOURCES_PATH = "src/test/resources/";

    // Writable test CSV file reset before every test method
    private static final File walletDatabase = new File(RESOURCES_PATH + "wallet.csv");

    /**
     * Runs automatically before each @Test method to ensure wallet.csv starts clean and empty.
     *
     * @throws IOException if file deletion or creation fails
     */
    @BeforeEach
    public void init() throws IOException {
        // LOG OUTPUT: Prints an INFO message showing the path of wallet.csv being reset
        LOG.info("Resetting wallet test database file: {}", walletDatabase.getAbsolutePath());
        if (walletDatabase.exists()) {
            // MODIFIES FILE ON DISK: Deletes old wallet.csv and recreates an empty one
            boolean deleted = walletDatabase.delete();
            boolean created = walletDatabase.createNewFile();
            // LOG OUTPUT: Prints a DEBUG message confirming file deletion and creation status
            LOG.debug("Existing wallet.csv deleted: {}, new file created: {}", deleted, created);
        }
    }

    /**
     * Tests that adding a badge or triggering invalid/conflicting state throws IOException as expected.
     * (Here the second dao.addBadge(badge) call is asserted to throw IOException.)
     */
    @Test
    public void testAddBadgeOnDatabaseException() {
        // LOG OUTPUT: Marks the start of testAddBadgeOnDatabaseException
        LOG.info("Starting testAddBadgeOnDatabaseException");

        try {
            DirectAccessBadgeWalletDAO dao = new DirectAccessBadgeWalletDAOImpl(RESOURCES_PATH + "wallet.csv");

            DateFormat format = new SimpleDateFormat("yyyy-MM-dd");
            Date begin = format.parse("2021-09-27");
            Date end = format.parse("2021-01-03");

            File image = new File(RESOURCES_PATH + "petite_image.png");
            DigitalBadge badge = new DigitalBadge("NFA033", begin, end, null, image);
            // MODIFIES FILE ON DISK: Writes the first badge entry into wallet.csv
            dao.addBadge(badge);
            // LOG OUTPUT: Prints a DEBUG message after adding the initial badge
            LOG.debug("Added initial badge with serial {}", badge.getSerial());

            assertThrows(IOException.class, () -> {
                // MODIFIES / ATTEMPTS TO WRITE TO FILE ON DISK: Expected to fail with IOException
                dao.addBadge(badge);
            });
            // LOG OUTPUT: Marks successful completion of testAddBadgeOnDatabaseException
            LOG.info("Finished testAddBadgeOnDatabaseException successfully");

        } catch (Exception e) {
            // LOG OUTPUT: Prints an ERROR message with exception stack trace if test fails
            LOG.error("Test failed! ", e);
            fail();
        }
    }

    /**
     * Tests adding three badges sequentially into wallet.csv via direct-access DAO and verifies
     * each line's badge ID, byte offset (position), original image byte size, and Base64 payload.
     */
    @Test
    public void testAddBadgeOnDatabase() {
        // LOG OUTPUT: Marks the start of testAddBadgeOnDatabase
        LOG.info("Starting testAddBadgeOnDatabase");

        try {
            DirectAccessBadgeWalletDAO dao = new DirectAccessBadgeWalletDAOImpl(RESOURCES_PATH + "wallet.csv");

            DateFormat format = new SimpleDateFormat("yyyy-MM-dd");
            Date begin = format.parse("2021-09-27");
            Date end = format.parse("2022-01-03");

            // 1st Badge
            File image = new File(RESOURCES_PATH + "petite_image.png");
            DigitalBadge badge1 = new DigitalBadge("NFA033", begin, end, null, image);
            // MODIFIES FILE ON DISK: Appends badge 1 record to wallet.csv
            dao.addBadge(badge1);
            // LOG OUTPUT: Prints a DEBUG message confirming badge 1 was added
            LOG.debug("Added badge 1 from file: {}", image.getName());

            // 2nd Badge
            File image2 = new File(RESOURCES_PATH + "petite_image_2.png");
            DigitalBadge badge2 = new DigitalBadge("NFA034", begin, end, null, image2);
            // MODIFIES FILE ON DISK: Appends badge 2 record to wallet.csv
            dao.addBadge(badge2);
            // LOG OUTPUT: Prints a DEBUG message confirming badge 2 was added
            LOG.debug("Added badge 2 from file: {}", image2.getName());

            // 3rd Badge
            File image3 = new File(RESOURCES_PATH + "superman.jpg");
            DigitalBadge badge3 = new DigitalBadge("NFA035", begin, end, null, image3);
            // MODIFIES FILE ON DISK: Appends badge 3 record to wallet.csv
            dao.addBadge(badge3);
            // LOG OUTPUT: Prints a DEBUG message confirming badge 3 was added
            LOG.debug("Added badge 3 from file: {}", image3.getName());

            try (BufferedReader reader = new BufferedReader(new FileReader(walletDatabase))) {

                ImageSerializer serializer = new ImageSerializerBase64Impl();

                String serializedImage = reader.readLine();
                // LOG OUTPUT: Prints an INFO message showing the full 1st line from wallet.csv
                LOG.info("Line 1:\n{}", serializedImage);
                String encodedImage = (String) serializer.serialize(image);
                serializedImage = serializedImage.replaceAll("\n", "").replaceAll("\r", "");
                String[] data = serializedImage.split(";");

                String serializedImage2 = reader.readLine();
                // LOG OUTPUT: Prints an INFO message showing the full 2nd line from wallet.csv
                LOG.info("Line 2:\n{}", serializedImage2);
                String encodedImage2 = (String) serializer.serialize(image2);
                serializedImage2 = serializedImage2.replaceAll("\n", "").replaceAll("\r", "");
                String[] data2 = serializedImage2.split(";");

                String serializedImage3 = reader.readLine();
                // LOG OUTPUT: Prints an INFO message showing the full 3rd line from wallet.csv
                LOG.info("Line 3:\n{}", serializedImage3);
                String encodedImage3 = (String) serializer.serialize(image3);
                serializedImage3 = serializedImage3.replaceAll("\n", "").replaceAll("\r", "");
                String[] data3 = serializedImage3.split(";");

                // Assertions for badge 1: id=1, offset=0, byte size, and Base64 content
                assertEquals(1, Integer.parseInt(data[0]));
                assertEquals(0, Integer.parseInt(data[1]));
                assertEquals(Files.size(image.toPath()), Long.parseLong(data[2]));
                assertEquals(encodedImage, data[6]);
                // LOG OUTPUT: Prints a DEBUG message confirming badge 1 assertions
                LOG.debug("Verified badge 1 fields (id={}, offset={}, size={})", data[0], data[1], data[2]);

                // Assertions for badge 2: id=2, offset=782, byte size, and Base64 content
                assertEquals(2, Integer.parseInt(data2[0]));
                assertEquals(782, Integer.parseInt(data2[1]));
                assertEquals(Files.size(image2.toPath()), Long.parseLong(data2[2]));
                assertEquals(encodedImage2, data2[6]);
                // LOG OUTPUT: Prints a DEBUG message confirming badge 2 assertions
                LOG.debug("Verified badge 2 fields (id={}, offset={}, size={})", data2[0], data2[1], data2[2]);

                // Assertions for badge 3: id=3, offset=2030, byte size, and Base64 content
                assertEquals(3, Integer.parseInt(data3[0]));
                assertEquals(2030, Integer.parseInt(data3[1]));
                assertEquals(Files.size(image3.toPath()), Long.parseLong(data3[2]));
                assertEquals(encodedImage3, data3[6]);
                // LOG OUTPUT: Prints a DEBUG message confirming badge 3 assertions
                LOG.debug("Verified badge 3 fields (id={}, offset={}, size={})", data3[0], data3[1], data3[2]);
            }

            // LOG OUTPUT: Marks successful completion of testAddBadgeOnDatabase
            LOG.info("Finished testAddBadgeOnDatabase successfully");

        } catch (Exception e) {
            // LOG OUTPUT: Prints an ERROR message with exception stack trace if test fails
            LOG.error("Test failed! ", e);
            fail();
        }
    }

    /**
     * Tests reading badges sequentially from db_wallet.csv, saving each extracted image to disk,
     * and verifying byte-for-byte equality against the original source images.
     */
    @Test
    public void testGetBadgeFromDatabase() {
        // LOG OUTPUT: Marks the start of testGetBadgeFromDatabase
        LOG.info("Starting testGetBadgeFromDatabase");

        try {
            BadgeWalletDAO dao = new MultiBadgeWalletDAOImpl(RESOURCES_PATH + "db_wallet.csv");

            File originImage1 = new File(RESOURCES_PATH + "petite_image.png");
            File originImage2 = new File(RESOURCES_PATH + "petite_image_2.png");
            File originImage3 = new File(RESOURCES_PATH + "superman.jpg");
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
            // LOG OUTPUT: Prints an ERROR message with exception stack trace if test fails
            LOG.error("Test failed! ", e);
            fail();
        }
    }

    /**
     * Tests adding four badges to wallet.csv, removing badge 3, and checking resulting metadata
     * via the helper method doTestGetMetadataWithDeletedRecords(...).
     */
    @Test
    public void testDeleteBadgeFromDatabase() {
        // LOG OUTPUT: Marks the start of testDeleteBadgeFromDatabase
        LOG.info("Starting testDeleteBadgeFromDatabase");

        try {
            DirectAccessBadgeWalletDAO dao = new DirectAccessBadgeWalletDAOImpl(RESOURCES_PATH + "wallet.csv");

            DateFormat format = new SimpleDateFormat("yyyy-MM-dd");
            Date begin = format.parse("2021-09-27");
            Date end = format.parse("2022-01-03");

            // 1st Badge
            File image = new File(RESOURCES_PATH + "petite_image.png");
            DigitalBadge badge1 = new DigitalBadge("NFA033", begin, end, null, image);
            // MODIFIES FILE ON DISK: Appends badge 1 to wallet.csv
            dao.addBadge(badge1);
            // 2nd Badge
            File image2 = new File(RESOURCES_PATH + "petite_image_2.png");
            DigitalBadge badge2 = new DigitalBadge("NFA034", begin, end, null, image2);
            // MODIFIES FILE ON DISK: Appends badge 2 to wallet.csv
            dao.addBadge(badge2);
            // 3rd Badge
            File image3 = new File(RESOURCES_PATH + "superman.jpg");
            DigitalBadge badge3 = new DigitalBadge("NFA035", begin, end, null, image3);
            // MODIFIES FILE ON DISK: Appends badge 3 to wallet.csv
            dao.addBadge(badge3);
            // 4th Badge
            DigitalBadge badge4 = new DigitalBadge("NFA036", begin, end, null, image);
            // MODIFIES FILE ON DISK: Appends badge 4 to wallet.csv
            dao.addBadge(badge4);
            // LOG OUTPUT: Prints a DEBUG message after adding all 4 badges
            LOG.debug("Added 4 badges to wallet.csv before removing badge 3");

            // MODIFIES FILE ON DISK: Removes or marks badge 3 as deleted in wallet.csv
            dao.removeBadge(badge3);
            // LOG OUTPUT: Prints a DEBUG message after removing badge 3
            LOG.debug("Removed badge 3 (serial={}) from wallet.csv", badge3.getSerial());

            doTestGetMetadataWithDeletedRecords("wallet.csv", 3);
            // LOG OUTPUT: Marks successful completion of testDeleteBadgeFromDatabase
            LOG.info("Finished testDeleteBadgeFromDatabase successfully");

        } catch (Exception e) {
            // LOG OUTPUT: Prints an ERROR message with exception stack trace if test fails
            LOG.error("Test failed! ", e);
            fail();
        }
    }

    /**
     * Tests reading wallet metadata from a pre-indexed database file (db_wallet_indexed.csv)
     * and checks the total badge count plus the first three sorted badge metadata entries.
     */
    @Test
    void testGetMetadata() throws IOException {
        // LOG OUTPUT: Marks the start of testGetMetadata
        LOG.info("Starting testGetMetadata");

        DirectAccessBadgeWalletDAO dao = new DirectAccessBadgeWalletDAOImpl(RESOURCES_PATH + "db_wallet_indexed.csv");
        Set<DigitalBadge> metaSet = dao.getWalletMetadata().getAllBadges();
        // LOG OUTPUT: Prints an INFO message with the full DigitalWallet metadata object
        LOG.info("And here is the Metadata: {}", dao.getWalletMetadata());

        assertEquals(7, metaSet.size());
        Iterator<DigitalBadge> it = new TreeSet(metaSet).iterator();
        assertEquals(new DigitalBadgeMetadata(1, 0, 557), it.next().getMetadata());
        assertEquals(new DigitalBadgeMetadata(2, 782, 906), it.next().getMetadata());
        assertEquals(new DigitalBadgeMetadata(3, 2030, 35664), it.next().getMetadata());
        // LOG OUTPUT: Marks successful completion of testGetMetadata
        LOG.info("Finished testGetMetadata successfully");
    }

    /**
     * Tests reading wallet metadata from db_wallet_deleted.csv, which already contains deleted entries.
     */
    @Test
    void testGetMetadataWithDeletedRecords() throws IOException {
        // LOG OUTPUT: Marks the start of testGetMetadataWithDeletedRecords
        LOG.info("Starting testGetMetadataWithDeletedRecords");

        doTestGetMetadataWithDeletedRecords("db_wallet_deleted.csv", 6);
        // LOG OUTPUT: Marks successful completion of testGetMetadataWithDeletedRecords
        LOG.info("Finished testGetMetadataWithDeletedRecords successfully");
    }

    /**
     * Shared helper method that verifies badge count, sorted badge metadata,
     * pending deletions count, and dead-line byte positions on a given wallet CSV file.
     */
    private void doTestGetMetadataWithDeletedRecords(String fileName, int finalBadgeQuantity) throws IOException {
        // LOG OUTPUT: Prints a DEBUG message indicating which file's metadata is being inspected
        LOG.debug("Inspecting wallet metadata with deleted records for file: {}", fileName);

        DirectAccessBadgeWalletDAO dao = new DirectAccessBadgeWalletDAOImpl(RESOURCES_PATH + fileName);
        DigitalWallet wallet = dao.getWalletMetadata();
        Set<DigitalBadge> metaSet = wallet.getAllBadges();
        // LOG OUTPUT: Prints an INFO message with the full DigitalWallet metadata object
        LOG.info("And here is the Metadata: {}", dao.getWalletMetadata());

        assertEquals(finalBadgeQuantity, metaSet.size());

        Iterator<DigitalBadge> it = new TreeSet(metaSet).iterator();
        DigitalBadge b1 = it.next();
        assertEquals(new DigitalBadgeMetadata(1, 0, 557), b1.getMetadata());
        DigitalBadge b2 = it.next();
        assertEquals(new DigitalBadgeMetadata(2, 782, 906), b2.getMetadata());
        DigitalBadge b3 = it.next();
        assertEquals(new DigitalBadgeMetadata(4, 49625, 557), b3.getMetadata());

        assertEquals(0, wallet.getDeletingBadges().size());
        assertEquals(1, wallet.getDeadLinesPositions().size());
        assertEquals(2030, wallet.getDeadLinesPositions().iterator().next());
        // LOG OUTPUT: Prints a DEBUG message confirming deleted-record metadata checks passed
        LOG.debug("Verified deleted-record metadata for {} (badges={}, deadLinePos=2030)", fileName, finalBadgeQuantity);
    }

    /**
     * Tests retrieving specific badges directly by matching their metadata from db_wallet_indexed.csv,
     * writing each extracted badge to an output image file, and comparing bytes with the originals.
     */
    @Test
    public void testGetBadgeFromDatabaseByMetadata() {
        // LOG OUTPUT: Marks the start of testGetBadgeFromDatabaseByMetadata
        LOG.info("Starting testGetBadgeFromDatabaseByMetadata");

        try {
            BadgeWalletDAO dao = new DirectAccessBadgeWalletDAOImpl(RESOURCES_PATH + "db_wallet_indexed.csv");

            File originImage1 = new File(RESOURCES_PATH + "petite_image.png");
            File originImage2 = new File(RESOURCES_PATH + "petite_image_2.png");
            File originImage3 = new File(RESOURCES_PATH + "superman.jpg");
            File extractedImage1 = new File(RESOURCES_PATH + "petite_image_ext.png");
            File extractedImage2 = new File(RESOURCES_PATH + "petite_image_2_ext.png");
            File extractedImage3 = new File(RESOURCES_PATH + "superman_ext.jpg");

            DateFormat format = new SimpleDateFormat("yyyy-MM-dd");
            Date begin = format.parse("2022-09-27");
            Date end = format.parse("2022-01-03");
            Date beginOld = format.parse("2021-09-27");
            Date endOld = format.parse("2021-01-03");
            DigitalBadge expectedBadge1 = new DigitalBadge("NFA033", begin, end, new DigitalBadgeMetadata(1, 0, 557), null);
            DigitalBadge expectedBadge2 = new DigitalBadge("NFA034", begin, end, new DigitalBadgeMetadata(2, 782, 906), null);
            DigitalBadge expectedBadge3 = new DigitalBadge("NFA035", beginOld, endOld, new DigitalBadgeMetadata(3, 2030, 35664), null);

            // CREATES / OVERWRITES FILES ON DISK: Writes extracted badges by metadata into *_ext.* files
            OutputStream fileBadgeStream1 = new FileOutputStream(extractedImage1);
            ((DirectAccessBadgeWalletDAOImpl) dao).getBadgeFromMetadata(fileBadgeStream1, expectedBadge1);
            OutputStream fileBadgeStream2 = new FileOutputStream(extractedImage2);
            ((DirectAccessBadgeWalletDAOImpl) dao).getBadgeFromMetadata(fileBadgeStream2, expectedBadge2);
            OutputStream fileBadgeStream3 = new FileOutputStream(extractedImage3);
            ((DirectAccessBadgeWalletDAOImpl) dao).getBadgeFromMetadata(fileBadgeStream3, expectedBadge3);

            assertArrayEquals(Files.readAllBytes(originImage1.toPath()), Files.readAllBytes(extractedImage1.toPath()));
            // LOG OUTPUT: Prints INFO confirmation after badge 1 byte comparison passes
            LOG.info("Badge 1 retrieved successfully");

            assertArrayEquals(Files.readAllBytes(originImage2.toPath()), Files.readAllBytes(extractedImage2.toPath()));
            // LOG OUTPUT: Prints INFO confirmation after badge 2 byte comparison passes
            LOG.info("Badge 2 retrieved successfully");

            assertArrayEquals(Files.readAllBytes(originImage3.toPath()), Files.readAllBytes(extractedImage3.toPath()));
            // LOG OUTPUT: Prints INFO confirmation after badge 3 byte comparison passes
            LOG.info("Badge 3 retrieved successfully");

            // LOG OUTPUT: Marks successful completion of testGetBadgeFromDatabaseByMetadata
            LOG.info("Finished testGetBadgeFromDatabaseByMetadata successfully");

        } catch (Exception e) {
            // LOG OUTPUT: Prints an ERROR message with exception stack trace if test fails
            LOG.error("Test failed! ", e);
            fail();
        }
    }

}
/*
 * ============================================================================
 * IMPORTANT SUMMARY FOR STUDENTS:
 * - Log4j2 prints INFO, DEBUG, and ERROR messages to the console/log output.
 * - wallet.csv is reset before every test in init() and modified by write/delete
 *   tests, while testGetBadgeFromDatabase() and testGetBadgeFromDatabaseByMetadata()
 *   create *_ext.* image files in src/test/resources/.
 * - Check git status after running tests if you want to remove temporary output
 *   files or revert changes to wallet.csv.
 * ============================================================================
 */