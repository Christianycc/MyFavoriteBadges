package fr.cnam.foad.nfa035.badges.core.streaming.serializer;

import fr.cnam.foad.nfa035.badges.core.streaming.media.ImageFrameMedia;

import java.io.IOException;
import java.io.InputStream;

/**
 * Interface définissant le comportement attendu d'un objet servant  à la désérialisation d'une image.
 * Ces objets doivent donc désérialiser à partir d'un média typé,
 * et il doit être possible d'en obtenir un flux de lecture pour l'obtention du contenu désérialisé.
 *
 * @param <M>
 */
public interface ImageStreamingDeserializer<M extends ImageFrameMedia> extends BadgeDeserializer<M> {

    /**
     * Permet de récupérer le flux de lecture et de désérialisation à partir du media
     *
     * @param media
     * @param <K>
     * @return
     * @throws IOException
     */
    <K extends InputStream> K getDeserializingStream(M media) throws IOException;

}
