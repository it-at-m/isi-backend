package de.muenchen.isi.domain.exception;

/**
 * Die Geometrie einer Verortung ist ungültig, z. B. ein Flurstück mit verschiedenen Polygonen.
 * <p>
 * Ungeprüft, damit die Transaktion beim Speichern zurückgerollt wird und keine Geometrie teilweise geschrieben ist.
 */
public class InvalidGeometrieException extends RuntimeException {

    public InvalidGeometrieException(final String message, final Throwable cause) {
        super(message, cause);
    }

    public InvalidGeometrieException(final String message) {
        super(message);
    }
}
