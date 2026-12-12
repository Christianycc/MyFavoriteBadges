package fr.cnam.foad.nfa035.badges.service;

import fr.cnam.foad.nfa035.badges.wallet.model.DigitalBadge;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import java.util.Set;

import static org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE;

/**
 * REST controller contract (named "*Service" in this project's package structure)
 * exposing CRUD operations for the digital badge wallet under "/_badges".
 *
 * Although named "Service" and implemented by a @RestController class, this interface
 * acts as the HTTP/REST boundary (routing, CORS for http://localhost:4200, HTTP status
 * codes, and OpenAPI/Swagger documentation) delegating persistence to the DAO layer.
 *
 * ============================================================================
 * IMPORTANT - FILE & STREAM I/O BEHAVIOR ACROSS ENDPOINTS:
 * - putBadge (PUT /_badges): Accepts multipart/form-data (badge data + image file)
 *   and writes/updates badge records and image bytes in the backing wallet file on disk.
 * - readBadge (POST /_badges): Streams badge image bytes over HTTP via
 *   StreamingResponseBody (does not create a local file on the server; optional
 *   attachment header prompts browser download on the client).
 * - getMetadata (GET /_badges/metas) & getBadge (GET /_badges/{badgeHash}):
 *   Read wallet metadata/entries from the backing wallet file.
 * - deleteBadge (DELETE /_badges): Removes/marks a badge as deleted in the backing
 *   wallet file on disk.
 * ============================================================================
 */
@CrossOrigin(origins = "http://localhost:4200")
@RequestMapping("/_badges")
public interface BadgesWalletRestService {

    /**
     * Creates a new badge or updates an existing one (Create + Update) using
     * multipart/form-data containing the badge payload and image file.
     *
     * @param badge   badge data / metadata to store
     * @param file    uploaded badge image file stream
     * @param request HTTP servlet request used to read multipart part metadata and build URI
     * @return ResponseEntity with 201 Created (new badge), 200 OK (updated badge),
     *         or 400 Bad Request on invalid/failed request
     * @throws ServletException if multipart/servlet request processing fails
     */
    @Operation(summary = "Adds a Badge to the Wallet",
            description = "Adds a new badge to the wallet, or updates it if it already exists"
    )
    @ApiResponse(responseCode = "201", description = "The badge was added")
    @ApiResponse(responseCode = "200", description = "The badge was updated")
    @ApiResponse(responseCode = "400", description = "The request is malformed")
    @Tag(name = "Badge")
    @PutMapping(consumes = { MULTIPART_FORM_DATA_VALUE })
    ResponseEntity putBadge(DigitalBadge badge, MultipartFile file, HttpServletRequest request) throws ServletException;

    /**
     * Retrieves and streams the image bytes of a badge from the wallet (Read).
     *
     * @param badge      badge identifier/metadata used to locate the stored badge image
     * @param attachment if true, sets Content-Disposition attachment header for download
     * @return ResponseEntity streaming the image bytes via StreamingResponseBody
     */
    @Operation(summary = "Retrieves a Badge's image from the Wallet",
            description = "Returns the image corresponding to the badge as a stream if it exists in the wallet"
    )
    @ApiResponse(responseCode = "200", description = "The badge was read normally")
    @ApiResponse(responseCode = "404", description = "The badge does not exist")
    @ApiResponse(responseCode = "400", description = "The request is malformed")
    @Tag(name = "Badge")
    @PostMapping
    ResponseEntity<StreamingResponseBody> readBadge(DigitalBadge badge, boolean attachment);

    /**
     * Retrieves metadata/index information for badges stored in the wallet (Read).
     *
     * @return ResponseEntity containing the set of DigitalBadge metadata entries
     */
    @Operation(summary = "Retrieves Wallet metadata",
            description = "Retrieves the wallet metadata, i.e., the index of badges stored in it"
    )
    @Tag(name = "Wallet")
    @GetMapping("/metas")
    ResponseEntity<Set<DigitalBadge>> getMetadata();

    /**
     * Retrieves metadata for a single badge by its MD5 hash (Read metadata only).
     *
     * @param badgeHash MD5 hash identifying the badge in the wallet
     * @return ResponseEntity with 200 OK and badge metadata, or 404 Not Found if absent
     */
    @Operation(summary = "Retrieves metadata for a single badge",
            description = "Retrieves metadata for a single badge from the Wallet using its MD5 hash"
    )
    @Tag(name = "Wallet")
    @ApiResponse(responseCode = "200", description = "The badge metadata was returned successfully")
    @ApiResponse(responseCode = "404", description = "The badge does not exist")
    @GetMapping(value = "/{badgeHash}")
    ResponseEntity<DigitalBadge> getBadge(String badgeHash);

    /**
     * Deletes a badge from the wallet if present (Delete).
     *
     * @param badge badge to remove from the wallet storage
     * @return ResponseEntity with 200 OK if deleted, 404 Not Found if absent,
     *         or 400 Bad Request on invalid/failed request
     */
    @Operation(summary = "Deletes a Badge from the Wallet",
            description = "Deletes the badge from the wallet if it is present"
    )
    @ApiResponse(responseCode = "200", description = "The badge was deleted successfully")
    @ApiResponse(responseCode = "404", description = "The badge does not exist")
    @ApiResponse(responseCode = "400", description = "The request is malformed")
    @Tag(name = "Badge")
    @DeleteMapping
    ResponseEntity deleteBadge(DigitalBadge badge);

}