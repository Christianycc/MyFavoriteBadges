package fr.cnam.foad.nfa035.badges.wallet.dao;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.cnam.foad.nfa035.badges.core.streaming.serializer.impl.db.json.ManagedImages;
import fr.cnam.foad.nfa035.badges.wallet.dao.impl.json.JSONBadgeWalletDAO;
import fr.cnam.foad.nfa035.badges.wallet.dao.impl.json.JSONBadgeWalletDAOImpl;
import fr.cnam.foad.nfa035.badges.wallet.model.DigitalBadge;
import fr.cnam.foad.nfa035.badges.wallet.model.DigitalBadgeMetadata;
import fr.cnam.foad.nfa035.badges.wallet.model.DigitalWallet;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.io.*;
import java.nio.file.Files;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test class for JSONBadgeWalletDAOImpl (JSON-backed direct-access badge wallet DAO).
 *
 * Tests adding badges, exception handling on duplicate/invalid add, reading wallet metadata
 * (sets, sorted maps, deleted entries, dead-line positions), extracting badges by full metadata
 * or strict metadata, removing badges, and rejecting mismatched/fraudulent badge metadata.
 *
 * ============================================================================
 * IMPORTANT - FILES MODIFIED OR CREATED DURING TEST EXECUTION:
 * 1. Modified / overwritten:
 *    - src/test/resources/wallet.json : Deleted and recreated empty before every test
 *      in init(), then written to by testAddBadgeOnDatabaseException(),
 *      testAddBadgeOnDatabase(), and testDeleteBadgeFromDatabase().
 * 2. Newly created on disk (left behind unless cleaned up):
 *    - src/test/resources/petite_image_ext.png (created by testGetBadgeFromDatabaseByMetadata()
 *      and testGetBadgeFromDatabaseByMetadataWithFraud())
 *    - src/test/resources/petite_image_2_ext.png (created by testGetBadgeFromDatabaseByMetadata()
 *      and testGetBadgeFromDatabaseByStrictMetadata())
 *    - src/test/resources/superman_ext.jpg (created by testGetBadgeFromDatabaseByMetadata())
 * 3. Read-only inputs (NOT modified by these tests):
 *    - src/test/resources/db_wallet.json
 *    - src/test/resources/db_wallet_delete.json
 *    - src/test/resources/petite_image.png
 *    - src/test/resources/petite_image_2.png
 *    - src/test/resources/superman.jpg
 * ============================================================================
 */
public class JSONBadgeWalletDAOTest {

    // Log4j2 logger used to trace test execution, metadata output, and errors
    private static final Logger LOG = LogManager.getLogger(JSONBadgeWalletDAOTest.class);

    // Base folder inside src/test/resources containing sample JSON files and images
    private static final String RESOURCES_PATH = "src/test/resources/";

    // Writable test JSON file reset before each test method
    private static final File walletDatabase = new File(RESOURCES_PATH + "wallet.json");

    /**
     * Runs automatically before each @Test method so wallet.json starts clean and empty.
     *
     * @throws IOException if file deletion or creation fails
     */
    @BeforeEach
    public void init() throws IOException {
        // LOG OUTPUT: Prints an INFO message showing the full path of wallet.json being reset
        LOG.info("Resetting wallet test database file: {}", walletDatabase.getAbsolutePath());
        if (walletDatabase.exists()) {
            // MODIFIES FILE ON DISK: Deletes existing wallet.json and creates a fresh empty file
            boolean deleted = walletDatabase.delete();
            boolean created = walletDatabase.createNewFile();
            // LOG OUTPUT: Prints a DEBUG message confirming file deletion and creation status
            LOG.debug("Existing wallet.json deleted: {}, new file created: {}", deleted, created);
        }
    }

    /**
     * Tests that adding the same badge a second time (or conflicting entry) throws IOException.
     */
    @Test
    public void testAddBadgeOnDatabaseException() {
        // LOG OUTPUT: Marks the start of testAddBadgeOnDatabaseException
        LOG.info("Starting testAddBadgeOnDatabaseException");

        try {
            DirectAccessBadgeWalletDAO dao = new JSONBadgeWalletDAOImpl(RESOURCES_PATH + "wallet.json");

            DateFormat format = new SimpleDateFormat("yyyy-MM-dd");
            Date begin = format.parse("2021-09-27");
            Date end = format.parse("2021-01-03");

            File image = new File(RESOURCES_PATH + "petite_image.png");
            DigitalBadge badge = new DigitalBadge("NFA033", begin, end, null, image);
            // MODIFIES FILE ON DISK: Writes the initial badge JSON line into wallet.json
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
     * Tests adding three badges into wallet.json via JSONBadgeWalletDAOImpl and verifies
     * each deserialized DigitalBadge and its image MIME type (png / jpg).
     */
    @Test
    public void testAddBadgeOnDatabase() {
        // LOG OUTPUT: Marks the start of testAddBadgeOnDatabase
        LOG.info("Starting testAddBadgeOnDatabase");

        try {
            DirectAccessBadgeWalletDAO dao = new JSONBadgeWalletDAOImpl(RESOURCES_PATH + "wallet.json");

            DateFormat format = new SimpleDateFormat("yyyy-MM-dd");
            Date begin = format.parse("2021-09-27");
            Date end = format.parse("2021-01-03");

            // 1st Badge
            File image = new File(RESOURCES_PATH + "petite_image.png");
            DigitalBadge badge1 = new DigitalBadge("NFA033", begin, end, null, image);
            // MODIFIES FILE ON DISK: Appends badge 1 JSON record to wallet.json
            dao.addBadge(badge1);
            // LOG OUTPUT: Prints a DEBUG message after adding badge 1
            LOG.debug("Added badge 1 from file: {}", image.getName());

            // 2nd Badge
            File image2 = new File(RESOURCES_PATH + "petite_image_2.png");
            DigitalBadge badge2 = new DigitalBadge("NFA034", begin, end, null, image2);
            // MODIFIES FILE ON DISK: Appends badge 2 JSON record to wallet.json
            dao.addBadge(badge2);
            // LOG OUTPUT: Prints a DEBUG message after adding badge 2
            LOG.debug("Added badge 2 from file: {}", image2.getName());

            // 3rd Badge
            File image3 = new File(RESOURCES_PATH + "superman.jpg");
            DigitalBadge badge3 = new DigitalBadge("NFA035", begin, end, null, image3);
            // MODIFIES FILE ON DISK: Appends badge 3 JSON record to wallet.json
            dao.addBadge(badge3);
            // LOG OUTPUT: Prints a DEBUG message after adding badge 3
            LOG.debug("Added badge 3 from file: {}", image3.getName());

            try (BufferedReader reader = new BufferedReader(new FileReader(walletDatabase))) {

                JsonFactory jsonFactory = new JsonFactory();
                jsonFactory.configure(JsonGenerator.Feature.AUTO_CLOSE_TARGET, false);
                ObjectMapper objectMapper = new ObjectMapper(jsonFactory);

                String serializedImage = reader.readLine();
                // LOG OUTPUT: Prints an INFO message showing the 1st JSON line from wallet.json
                LOG.info("Line 1:\n{}", serializedImage);
                DigitalBadge serializedBadge1 = objectMapper.readValue(
                        serializedImage.split(",\\{\"payload")[0].split(".*badge\":")[1],
                        DigitalBadge.class
                );

                String serializedImage2 = reader.readLine();
                // LOG OUTPUT: Prints an INFO message showing the 2nd JSON line from wallet.json
                LOG.info("Line 2:\n{}", serializedImage2);
                DigitalBadge serializedBadge2 = objectMapper.readValue(
                        serializedImage2.split(",\\{\"payload")[0].split(".*badge\":")[1],
                        DigitalBadge.class
                );

                String serializedImage3 = reader.readLine();
                // LOG OUTPUT: Prints an INFO message showing the 3rd JSON line from wallet.json
                LOG.info("Line 3:\n{}", serializedImage3);
                DigitalBadge serializedBadge3 = objectMapper.readValue(
                        serializedImage3.split(",\\{\"payload")[0].split(".*badge\":")[1],
                        DigitalBadge.class
                );

                // Assertions for badge equality and MIME image types
                assertEquals(badge1, serializedBadge1);
                String mime1 = serializedBadge1.getMetadata().getImageType();
                assertEquals(ManagedImages.valueOf(mime1.substring(mime1.lastIndexOf('/') + 1)).getMimeType(), ManagedImages.png.getMimeType());

                assertEquals(badge2, serializedBadge2);
                String mime2 = serializedBadge2.getMetadata().getImageType();
                assertEquals(ManagedImages.valueOf(mime2.substring(mime1.lastIndexOf('/') + 1)).getMimeType(), ManagedImages.png.getMimeType());

                assertEquals(badge3, serializedBadge3);
                String mime3 = serializedBadge3.getMetadata().getImageType();
                assertEquals(ManagedImages.valueOf(mime3.substring(mime1.lastIndexOf('/') + 1)).getMimeType(), ManagedImages.jpg.getMimeType());
                // LOG OUTPUT: Prints a DEBUG message confirming all 3 badges and MIME types matched
                LOG.debug("Verified badge 1, 2, and 3 deserialization and MIME types");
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
     * Tests reading wallet metadata from db_wallet.json and verifies badge count,
     * sorted metadata entries (id, position, image size), and MIME types.
     */
    @Test
    void testGetMetadata() throws IOException {
        // LOG OUTPUT: Marks the start of testGetMetadata
        LOG.info("Starting testGetMetadata");

        DirectAccessBadgeWalletDAO dao = new JSONBadgeWalletDAOImpl(RESOURCES_PATH + "db_wallet.json");
        Set<DigitalBadge> metaSet = dao.getWalletMetadata().getAllBadges();
        // LOG OUTPUT: Prints an INFO message with the retrieved DigitalWallet metadata
        LOG.info("And here is the Metadata: {}", dao.getWalletMetadata());

        assertEquals(3, metaSet.size());
        Iterator<DigitalBadge> it = new TreeSet(metaSet).iterator();
        DigitalBadge b1 = it.next();
        assertEquals(new DigitalBadgeMetadata(1, 0, 557), b1.getMetadata());
        DigitalBadge b2 = it.next();
        assertEquals(new DigitalBadgeMetadata(2, 919, 906), b2.getMetadata());
        DigitalBadge b3 = it.next();
        assertEquals(new DigitalBadgeMetadata(3, 2303, 35664), b3.getMetadata());

        String mime1 = b1.getMetadata().getImageType();
        assertEquals(ManagedImages.valueOf(mime1.substring(mime1.lastIndexOf('/') + 1)).getMimeType(), ManagedImages.png.getMimeType());
        String mime2 = b2.getMetadata().getImageType();
        assertEquals(ManagedImages.valueOf(mime2.substring(mime1.lastIndexOf('/') + 1)).getMimeType(), ManagedImages.png.getMimeType());
        String mime3 = b3.getMetadata().getImageType();
        assertEquals(ManagedImages.valueOf(mime3.substring(mime1.lastIndexOf('/') + 1)).getMimeType(), ManagedImages.jpg.getMimeType());

        // LOG OUTPUT: Marks successful completion of testGetMetadata
        LOG.info("Finished testGetMetadata successfully");
    }

    /**
     * Tests reading wallet metadata from db_wallet_delete.json, which includes deleted records.
     */
    @Test
    void testGetMetadataWithDeletedRecords() throws IOException {
        // LOG OUTPUT: Marks the start of testGetMetadataWithDeletedRecords
        LOG.info("Starting testGetMetadataWithDeletedRecords");

        doTestGetMetadataWithDeletedRecords("db_wallet_delete.json");

        // LOG OUTPUT: Marks successful completion of testGetMetadataWithDeletedRecords
        LOG.info("Finished testGetMetadataWithDeletedRecords successfully");
    }

    /**
     * Shared helper method that checks active badge count, sorted badge metadata,
     * iterator exhaustion, pending deletions, dead-line byte position, and MIME types.
     */
    private void doTestGetMetadataWithDeletedRecords(String fileName) throws IOException {
        // LOG OUTPUT: Prints a DEBUG message showing which JSON wallet file is being checked
        LOG.debug("Checking metadata with deleted records for file: {}", fileName);

        DirectAccessBadgeWalletDAO dao = new JSONBadgeWalletDAOImpl(RESOURCES_PATH + fileName);
        DigitalWallet wallet = dao.getWalletMetadata();
        Set<DigitalBadge> metaSet = wallet.getAllBadges();
        // LOG OUTPUT: Prints an INFO message with the retrieved DigitalWallet metadata
        LOG.info("And here is the Metadata: {}", dao.getWalletMetadata());

        assertEquals(2, metaSet.size());

        Iterator<DigitalBadge> it = new TreeSet(metaSet).iterator();
        DigitalBadge b1 = it.next();
        assertEquals(new DigitalBadgeMetadata(1, 0, 557), b1.getMetadata());
        DigitalBadge b2 = it.next();
        assertEquals(new DigitalBadgeMetadata(2, 919, 906), b2.getMetadata());

        assertThrows(NoSuchElementException.class, new Executable() {
            @Override
            public void execute() throws Throwable {
                it.next();
            }
        });

        assertEquals(0, wallet.getDeletingBadges().size());
        assertEquals(1, wallet.getDeadLinesPositions().size());
        assertEquals(2303, wallet.getDeadLinesPositions().iterator().next());

        String mime1 = b1.getMetadata().getImageType();
        assertEquals(ManagedImages.valueOf(mime1.substring(mime1.lastIndexOf('/') + 1)).getMimeType(), ManagedImages.png.getMimeType());
        String mime2 = b2.getMetadata().getImageType();
        assertEquals(ManagedImages.valueOf(mime2.substring(mime1.lastIndexOf('/') + 1)).getMimeType(), ManagedImages.png.getMimeType());
        // LOG OUTPUT: Prints a DEBUG message confirming deleted-record checks passed
        LOG.debug("Verified deleted-record metadata for {} (activeBadges=2, deadLinePos=2303)", fileName);
    }

    /**
     * Tests retrieving the metadata map (DigitalBadge -> DigitalBadgeMetadata) from db_wallet.json.
     */
    @Test
    void testGetMetadataMap() throws IOException {
        // LOG OUTPUT: Marks the start of testGetMetadataMap
        LOG.info("Starting testGetMetadataMap");

        JSONBadgeWalletDAO dao = new JSONBadgeWalletDAOImpl(RESOURCES_PATH + "db_wallet.json");
        Map<DigitalBadge, DigitalBadgeMetadata> metaMap = dao.getWalletMetadataMap();
        // LOG OUTPUT: Prints an INFO message with the sorted metadata map / wallet state
        LOG.info("And here is the Metadata as a sorted Map: {}", dao.getWalletMetadata());

        assertEquals(3, metaMap.size());
        Iterator<DigitalBadge> it = metaMap.keySet().iterator();
        assertEquals(new DigitalBadgeMetadata(1, 0, 557), metaMap.get(it.next()));
        assertEquals(new DigitalBadgeMetadata(2, 919, 906), metaMap.get(it.next()));
        assertEquals(new DigitalBadgeMetadata(3, 2303, 35664), metaMap.get(it.next()));

        // LOG OUTPUT: Marks successful completion of testGetMetadataMap
        LOG.info("Finished testGetMetadataMap successfully");
    }

    /**
     * Tests extracting badges by full DigitalBadge metadata from db_wallet.json into output image
     * files and verifying byte-for-byte equality with the original source images.
     */
    @Test
    public void testGetBadgeFromDatabaseByMetadata() {
        // LOG OUTPUT: Marks the start of testGetBadgeFromDatabaseByMetadata
        LOG.info("Starting testGetBadgeFromDatabaseByMetadata");

        try {
            DirectAccessBadgeWalletDAO dao = new JSONBadgeWalletDAOImpl(RESOURCES_PATH + "db_wallet.json");

            File originImage1 = new File(RESOURCES_PATH + "petite_image.png");
            File originImage2 = new File(RESOURCES_PATH + "petite_image_2.png");
            File originImage3 = new File(RESOURCES_PATH + "superman.jpg");
            File extractedImage1 = new File(RESOURCES_PATH + "petite_image_ext.png");
            File extractedImage2 = new File(RESOURCES_PATH + "petite_image_2_ext.png");
            File extractedImage3 = new File(RESOURCES_PATH + "superman_ext.jpg");

            DateFormat format = new SimpleDateFormat("yyyy-MM-dd");
            Date begin = format.parse("2021-09-27");
            Date end = format.parse("2021-01-03");
            DigitalBadge expectedBadge1 = new DigitalBadge("NFA033", begin, end, new DigitalBadgeMetadata(1, 0, 557), null);
            DigitalBadge expectedBadge2 = new DigitalBadge("NFA034", begin, end, new DigitalBadgeMetadata(2, 919, 906), null);
            DigitalBadge expectedBadge3 = new DigitalBadge("NFA035", begin, end, new DigitalBadgeMetadata(3, 2303, 35664), null);

            // CREATES / OVERWRITES FILES ON DISK: Writes extracted badges 1, 2, and 3 to *_ext.* files
            OutputStream fileBadgeStream1 = new FileOutputStream(extractedImage1);
            dao.getBadgeFromMetadata(fileBadgeStream1, expectedBadge1);
            OutputStream fileBadgeStream2 = new FileOutputStream(extractedImage2);
            dao.getBadgeFromMetadata(fileBadgeStream2, expectedBadge2);
            OutputStream fileBadgeStream3 = new FileOutputStream(extractedImage3);
            dao.getBadgeFromMetadata(fileBadgeStream3, expectedBadge3);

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

    /**
     * Tests extracting a badge using strict DigitalBadgeMetadata (id, offset, image size)
     * from db_wallet.json and verifies the extracted image bytes against petite_image_2.png.
     */
    @Test
    public void testGetBadgeFromDatabaseByStrictMetadata() {
        // LOG OUTPUT: Marks the start of testGetBadgeFromDatabaseByStrictMetadata
        LOG.info("Starting testGetBadgeFromDatabaseByStrictMetadata");

        try {
            JSONBadgeWalletDAO dao = new JSONBadgeWalletDAOImpl(RESOURCES_PATH + "db_wallet.json");

            File originImage = new File(RESOURCES_PATH + "petite_image_2.png");
            File extractedImage = new File(RESOURCES_PATH + "petite_image_2_ext.png");

            DateFormat format = new SimpleDateFormat("yyyy-MM-dd");
            Date begin = format.parse("2021-09-27");
            Date end = format.parse("2021-01-03");
            DigitalBadgeMetadata badgeMetas = new DigitalBadgeMetadata(2, 919, 906);

            // CREATES / OVERWRITES FILE ON DISK: Writes extracted badge 2 to petite_image_2_ext.png
            OutputStream fileBadgeStream = new FileOutputStream(extractedImage);
            dao.getBadgeFromMetadata(fileBadgeStream, badgeMetas);

            assertArrayEquals(Files.readAllBytes(originImage.toPath()), Files.readAllBytes(extractedImage.toPath()));
            // LOG OUTPUT: Prints INFO confirmation after badge 2 byte comparison passes
            LOG.info("Badge 2 retrieved successfully");
            // LOG OUTPUT: Marks successful completion of testGetBadgeFromDatabaseByStrictMetadata
            LOG.info("Finished testGetBadgeFromDatabaseByStrictMetadata successfully");

        } catch (Exception e) {
            // LOG OUTPUT: Prints an ERROR message with exception stack trace if test fails
            LOG.error("Test failed! ", e);
            fail();
        }
    }

    /**
     * Tests adding three badges into wallet.json, removing badge 3, and verifying the resulting
     * metadata via doTestGetMetadataWithDeletedRecords("wallet.json").
     */
    @Test
    public void testDeleteBadgeFromDatabase() {
        // LOG OUTPUT: Marks the start of testDeleteBadgeFromDatabase
        LOG.info("Starting testDeleteBadgeFromDatabase");

        try {
            JSONBadgeWalletDAO dao = new JSONBadgeWalletDAOImpl(RESOURCES_PATH + "wallet.json");

            DateFormat format = new SimpleDateFormat("yyyy-MM-dd");
            Date begin = format.parse("2021-09-27");
            Date end = format.parse("2022-01-03");

            // 1st Badge
            File image = new File(RESOURCES_PATH + "petite_image.png");
            DigitalBadge badge1 = new DigitalBadge("NFA033", begin, end, null, image);
            // MODIFIES FILE ON DISK: Appends badge 1 JSON record to wallet.json
            dao.addBadge(badge1);
            // 2nd Badge
            File image2 = new File(RESOURCES_PATH + "petite_image_2.png");
            DigitalBadge badge2 = new DigitalBadge("NFA034", begin, end, null, image2);
            // MODIFIES FILE ON DISK: Appends badge 2 JSON record to wallet.json
            dao.addBadge(badge2);
            // 3rd Badge
            File image3 = new File(RESOURCES_PATH + "superman.jpg");
            DigitalBadge badge3 = new DigitalBadge("NFA035", begin, end, null, image3);
            // MODIFIES FILE ON DISK: Appends badge 3 JSON record to wallet.json
            dao.addBadge(badge3);
            // LOG OUTPUT: Prints a DEBUG message after adding 3 badges to wallet.json
            LOG.debug("Added 3 badges to wallet.json before removing badge 3");

            // MODIFIES FILE ON DISK: Removes or marks badge 3 as deleted in wallet.json
            dao.removeBadge(badge3);
            // LOG OUTPUT: Prints a DEBUG message after removing badge 3
            LOG.debug("Removed badge 3 (serial={}) from wallet.json", badge3.getSerial());

            doTestGetMetadataWithDeletedRecords("wallet.json");
            // LOG OUTPUT: Marks successful completion of testDeleteBadgeFromDatabase
            LOG.info("Finished testDeleteBadgeFromDatabase successfully");

        } catch (Exception e) {
            // LOG OUTPUT: Prints an ERROR message with exception stack trace if test fails
            LOG.error("Test failed! ", e);
            fail();
        }
    }

    /**
     * Tests that attempting to retrieve a badge when the supplied serial ("SUPER_STAR") does not
     * match the stored badge throws IOException, while the already-opened output file still has
     * original bytes in this test setup.
     */
    @Test
    public void testGetBadgeFromDatabaseByMetadataWithFraud() {
        // LOG OUTPUT: Marks the start of testGetBadgeFromDatabaseByMetadataWithFraud
        LOG.info("Starting testGetBadgeFromDatabaseByMetadataWithFraud");

        try {
            DirectAccessBadgeWalletDAO dao = new JSONBadgeWalletDAOImpl(RESOURCES_PATH + "db_wallet.json");

            File originImage1 = new File(RESOURCES_PATH + "petite_image.png");
            File extractedImage1 = new File(RESOURCES_PATH + "petite_image_ext.png");

            DateFormat format = new SimpleDateFormat("yyyy-MM-dd");
            Date begin = format.parse("2021-09-27");
            Date end = format.parse("2021-01-03");
            DigitalBadge expectedBadge1 = new DigitalBadge("SUPER_STAR", begin, end, new DigitalBadgeMetadata(1, 0, 557), null);

            // CREATES / OVERWRITES FILE ON DISK: Opens petite_image_ext.png output stream
            OutputStream fileBadgeStream1 = new FileOutputStream(extractedImage1);
            assertThrows(IOException.class, () -> {
                dao.getBadgeFromMetadata(fileBadgeStream1, expectedBadge1);
            });
            // LOG OUTPUT: Prints a DEBUG message confirming IOException was thrown on mismatched serial
            LOG.debug("Expected IOException thrown for mismatched serial: {}", expectedBadge1.getSerial());

            assertArrayEquals(Files.readAllBytes(originImage1.toPath()), Files.readAllBytes(extractedImage1.toPath()));
            // LOG OUTPUT: Prints INFO confirmation after badge 1 byte comparison passes
            LOG.info("Badge 1 retrieved successfully");
            // LOG OUTPUT: Marks successful completion of testGetBadgeFromDatabaseByMetadataWithFraud
            LOG.info("Finished testGetBadgeFromDatabaseByMetadataWithFraud successfully");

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
 * - wallet.json is reset before each test in init() and modified by add/delete
 *   tests, while extraction tests create *_ext.* image files in src/test/resources/.
 * - Check git status after running tests if you want to remove temporary output
 *   files or revert changes to wallet.json.
 * ============================================================================
 */