package fr.cnam.foad.nfa035.badges.service.impl;

import fr.cnam.foad.nfa035.badges.service.BadgesWalletRestService;
import fr.cnam.foad.nfa035.badges.wallet.dao.impl.json.JSONBadgeWalletDAO;
import fr.cnam.foad.nfa035.badges.wallet.model.DigitalBadge;
import fr.cnam.foad.nfa035.badges.wallet.model.DigitalBadgeMetadata;
import org.apache.catalina.connector.Connector;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.web.embedded.tomcat.TomcatConnectorCustomizer;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.servlet.server.ConfigurableServletWebServerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Set;
import java.util.SortedMap;

/**
 * REST controller implementing BadgesWalletRestService on top of JSONBadgeWalletDAO.
 *
 * Exposes HTTP endpoints to create/update badges (multipart JSON + image file),
 * inspect badge details by hash, stream badge image bytes, read wallet metadata,
 * and remove badges from the underlying JSON wallet file.
 *
 * ============================================================================
 * IMPORTANT - FILE & STREAM I/O OPERATIONS IN THIS CONTROLLER:
 * - This controller delegates persistence to jsonBadgeDao (JSONBadgeWalletDAO),
 *   which reads and modifies the backing JSON wallet file on disk during add/remove
 *   operations and reads from it during metadata/hash/stream lookups.
 * - putBadge(...) receives an uploaded MultipartFile stream (file.getInputStream())
 *   and writes it into the wallet storage; if a matching badge already exists, it
 *   first removes the existing entry and then adds the new one.
 * - readBadge(...) streams badge image bytes asynchronously via StreamingResponseBody
 *   into the HTTP response OutputStream (rather than creating a standalone file on disk).
 * - Error handling currently prints stack traces via e.printStackTrace() rather than
 *   using a Logger instance (consider adding a SLF4J / Log4j2 logger for production).
 * ============================================================================
 */
@RestController
public class BadgesWalletRestServiceImpl implements BadgesWalletRestService {

    // Injects the JSON-backed badge wallet DAO bean qualified as "jsonBadge"
    @Qualifier("jsonBadge")
    @Autowired
    JSONBadgeWalletDAO jsonBadgeDao;

    /**
     * Customizes the embedded Tomcat connector to allow special query characters
     * ('|', '{', '}', '[', ']') in request query strings.
     *
     * @return configured servlet web server factory
     */
    @Bean
    public ConfigurableServletWebServerFactory webServerFactory() {
        TomcatServletWebServerFactory factory = new TomcatServletWebServerFactory();
        factory.addConnectorCustomizers(new TomcatConnectorCustomizer() {
            @Override
            public void customize(Connector connector) {
                connector.setProperty("relaxedQueryChars", "|{}[]");
            }
        });
        return factory;
    }

    /**
     * Creates a new badge or replaces an existing one using a multipart request
     * containing badge data ("badge" part) and an image file ("file" part).
     *
     * @param badge   the badge payload/metadata to store
     * @param file    the uploaded badge image file
     * @param request the HTTP servlet request used to inspect multipart part details and build URI
     * @return ResponseEntity with 200 OK on update, 201 Created with Location header on insert,
     *         or 400 Bad Request on I/O or URI error
     */
    @Override
    public ResponseEntity putBadge(
            @RequestPart DigitalBadge badge,
            @RequestPart MultipartFile file, HttpServletRequest request) throws ServletException {
        try {
            // Reads current wallet metadata map (modifies/reads backing wallet file via DAO)
            SortedMap<DigitalBadge, DigitalBadgeMetadata> badges = jsonBadgeDao.getWalletMetadataMap();

            // Incoming metadata is overridden/populated here from the uploaded file part
            DigitalBadgeMetadata meta = new DigitalBadgeMetadata();
            meta.setImageSize(request.getPart("file").getSize());
            badge.setMetadata(meta);
            // If content-type is e.g. "image/jpeg", storing it as a File name lets downstream
            // logic extract the subtype ("jpeg") to resolve the proper MIME type
            badge.setBadge(new File(request.getPart("file").getContentType()));

            if (badges.keySet().stream().anyMatch(b -> b.equals(badge))) {
                // MODIFIES WALLET FILE ON DISK: Update flow removes existing badge and adds updated stream
                jsonBadgeDao.removeBadge(badge);
                jsonBadgeDao.addBadge(badge, file.getInputStream());
                return ResponseEntity.ok().build();
            } else {
                // MODIFIES WALLET FILE ON DISK: Appends new badge and image stream to wallet storage
                jsonBadgeDao.addBadge(badge, file.getInputStream());
                return ResponseEntity.created(new URI(request.getRequestURL().toString() + "/" + badge.getMD5Hash())).build();
            }
        } catch (IOException | URISyntaxException e) {
            // CONSOLE / STDERR OUTPUT: Prints exception stack trace on failure
            e.printStackTrace();
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Retrieves a single DigitalBadge record by its MD5 hash identifier.
     *
     * @param badgeHash the hash identifier of the badge to look up
     * @return ResponseEntity with 200 OK and the badge body, or 404 Not Found on I/O error
     */
    @Override
    public ResponseEntity<DigitalBadge> getBadge(@PathVariable String badgeHash) {

        try {
            return ResponseEntity.ok().body(jsonBadgeDao.getWalletMapByHash().get(badgeHash));
        } catch (IOException e) {
            // CONSOLE / STDERR OUTPUT: Prints exception stack trace on failure
            e.printStackTrace();
            return ResponseEntity.notFound().build();
        }

    }

    /**
     * Streams the binary image of a badge to the HTTP response output stream,
     * optionally setting a Content-Disposition attachment header for file download.
     *
     * @param badge      the badge metadata/identifier used to locate and stream the image
     * @param attachment if true, instructs the client to download the image as an attachment
     * @return ResponseEntity containing a StreamingResponseBody with MIME and optional attachment headers
     */
    @Override
    public ResponseEntity<StreamingResponseBody> readBadge(@RequestBody DigitalBadge badge, @RequestParam(required = false) boolean attachment) {

        // STREAM OUTPUT: Writes badge image bytes into the HTTP response outputStream when executed
        StreamingResponseBody responseBody = outputStream -> {
            jsonBadgeDao.getBadgeFromMetadata(outputStream, badge);
        };
        // TODO: Ensure image MIME type is consistently populated in badge metadata
        String imageType = badge.getMetadata().getImageType();
        MediaType mimeType = imageType == null ? MediaType.valueOf("image/png") : MediaType.valueOf(imageType);
        String fileName = badge.getSerial();
        HttpHeaders responseHeaders = new HttpHeaders();
        if (attachment) {
            responseHeaders.add("content-disposition", "attachment; filename=" + fileName);
        }
        return ResponseEntity.ok().headers(responseHeaders).contentType(mimeType)
                .body(responseBody);

    }

    /**
     * Returns all stored DigitalBadge entries/metadata from the wallet.
     *
     * @return ResponseEntity with 200 OK and the set of badges, or 404 Not Found on I/O error
     */
    @Override
    public ResponseEntity<Set<DigitalBadge>> getMetadata() {
        try {
            return ResponseEntity.ok().body(jsonBadgeDao.getWalletMetadata().getAllBadges());
        } catch (IOException e) {
            // CONSOLE / STDERR OUTPUT: Prints exception stack trace on failure
            e.printStackTrace();
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Deletes a badge from the wallet if it exists in the current metadata map.
     *
     * @param badge the badge to delete
     * @return ResponseEntity with 200 OK if deleted, 404 Not Found if absent,
     *         or 400 Bad Request on I/O error
     */

    /**@Override
    public ResponseEntity deleteBadge(@RequestBody DigitalBadge badge) {
        try {
            SortedMap<DigitalBadge, DigitalBadgeMetadata> badges = jsonBadgeDao.getWalletMetadataMap();
            if (badges.containsKey(badge)) {
                // MODIFIES WALLET FILE ON DISK: Removes/marks the matching badge as deleted
                jsonBadgeDao.removeBadge(badge);
                return ResponseEntity.ok().build();
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (IOException e) {
            // CONSOLE / STDERR OUTPUT: Prints exception stack trace on failure
            e.printStackTrace();
            return ResponseEntity.badRequest().build();
        }
    }
    */

    @Override
    public ResponseEntity deleteBadge(@RequestBody DigitalBadge badge) {
        try {
            SortedMap<DigitalBadge, DigitalBadgeMetadata> badges = jsonBadgeDao.getWalletMetadataMap();
            DigitalBadge existingBadge = badges.keySet().stream()
                    .filter(b -> b.equals(badge))
                    .findFirst()
                    .orElse(null);

            if (existingBadge != null) {
                jsonBadgeDao.removeBadge(existingBadge);
                return ResponseEntity.ok().build();
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().build();
        }
    }


}