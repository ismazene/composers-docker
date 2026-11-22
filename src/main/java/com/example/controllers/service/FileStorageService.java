package com.example.controllers.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.example.controllers.exception.InvalidFileException;

/** Guarda, devuelve y borra las imagenes que se suben (basado en el ejemplo del tema). */
@Service
public class FileStorageService {
    // Path (java.nio.file) representa una ruta del sistema de ficheros. No comprueba que exista,
    // solo es la "direccion". Con resolve() se le van añadiendo trozos.
    private final Path rootLocation;

    public FileStorageService(@Value("${app.upload-dir:uploadDir}") String uploadDir) throws IOException {
        this.rootLocation = Path.of(uploadDir).toAbsolutePath().normalize();
        // Files tiene metodos estaticos para trabajar con ficheros y carpetas.
        // createDirectories crea la carpeta (y las de encima) si no existe; si ya existe no hace nada
        Files.createDirectories(rootLocation);
    }

    public String store(MultipartFile file) {
        // MultipartFile es el fichero que llega en el formulario multipart/form-data
        if (file == null || file.isEmpty()) throw new InvalidFileException("No has elegido ninguna imagen");

        // StringUtils.cleanPath normaliza la ruta: quita cosas como "carpeta/../" y cambia \ por /
        String filename = StringUtils.cleanPath(file.getOriginalFilename() == null ? "" : file.getOriginalFilename());
        // Si aun asi lleva ".." alguien intenta salirse de la carpeta (path traversal)
        if (filename.contains("..")) throw new InvalidFileException("Nombre de fichero no válido");

        // getContentType es el tipo MIME que manda el navegador (image/png, image/jpeg...)
        String type = file.getContentType();
        if (type == null || !type.startsWith("image/")) throw new InvalidFileException("El fichero tiene que ser una imagen");

        // getFilenameExtension devuelve lo que hay despues del ultimo punto ("png") o null
        String extension = StringUtils.getFilenameExtension(filename);
        if (extension == null || !extension.matches("[A-Za-z0-9]{1,5}")) throw new InvalidFileException("La imagen no tiene una extensión válida");

        // El nombre lo pongo yo (milisegundos actuales) para que no se repita ni se pise con otro
        String storedFilename = System.currentTimeMillis() + "." + extension.toLowerCase();

        // InputStream es un flujo de bytes de entrada: se va leyendo el fichero poco a poco.
        // Con try-with-resources se cierra solo al terminar, aunque haya un error
        try (InputStream inputStream = file.getInputStream()) {
            // Files.copy copia los bytes del flujo al fichero destino; REPLACE_EXISTING lo sobrescribe si ya existe
            Files.copy(inputStream, rootLocation.resolve(storedFilename), StandardCopyOption.REPLACE_EXISTING);
            return storedFilename;
        } catch (IOException ioe) {
            throw new InvalidFileException("Error al guardar la imagen");
        }
    }

    public void delete(String filename) {
        try {
            Path file = resolve(filename);
            // Files.exists comprueba si el fichero existe de verdad en el disco
            if (!Files.exists(file)) throw new InvalidFileException("El fichero no existe");
            Files.delete(file);
        } catch (IOException ioe) {
            throw new InvalidFileException("Error al borrar el fichero");
        }
    }

    public Path getPath(String filename) {
        return resolve(filename);
    }

    public Resource loadAsResource(String filename) {
        try {
            Path file = resolve(filename);
            // Resource es la interfaz de Spring para cualquier recurso (fichero, classpath, url...).
            // UrlResource es una implementacion que lo carga desde una URL; toUri() pasa la ruta a file:///...
            Resource resource = new UrlResource(file.toUri());
            // exists() mira si existe y isReadable() si se puede leer
            if (resource.exists() && resource.isReadable()) return resource;
            throw new InvalidFileException("No se puede leer el fichero " + filename);
        } catch (IOException e) {
            throw new InvalidFileException("No se puede leer el fichero " + filename);
        }
    }

    // resolve + normalize y compruebo que sigue dentro de la carpeta (que no pidan /files/..%2F..%2Fpom.xml)
    private Path resolve(String filename) {
        Path file = rootLocation.resolve(filename).normalize();
        if (!file.startsWith(rootLocation)) throw new InvalidFileException("Ruta no permitida");
        return file;
    }
}
