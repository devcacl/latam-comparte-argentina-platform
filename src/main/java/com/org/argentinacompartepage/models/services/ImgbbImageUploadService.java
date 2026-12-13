package com.org.argentinacompartepage.models.services;

import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.mime.MultipartEntityBuilder;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Uploads images to imgbb.com. The API key comes from the IMGBB_API_KEY
 * environment variable (property app.imgbb.api-key) and is never stored in code.
 */
@Service
public class ImgbbImageUploadService implements ImageUploadService {

    private static final Logger log = LoggerFactory.getLogger(ImgbbImageUploadService.class);
    private static final String UPLOAD_URL = "https://api.imgbb.com/1/upload";

    private final String apiKey;

    public ImgbbImageUploadService(@Value("${app.imgbb.api-key:}") String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public String upload(MultipartFile image) throws IOException {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IOException("La carga de imagenes no esta configurada (falta IMGBB_API_KEY).");
        }

        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpPost httpPost = new HttpPost(UPLOAD_URL);
            HttpEntity multipart = MultipartEntityBuilder.create()
                    .addTextBody("key", apiKey, ContentType.TEXT_PLAIN)
                    .addBinaryBody("image", image.getInputStream(), ContentType.DEFAULT_BINARY,
                            image.getOriginalFilename())
                    .build();
            httpPost.setEntity(multipart);

            HttpResponse response = httpClient.execute(httpPost);
            HttpEntity responseEntity = response.getEntity();
            String body = responseEntity != null ? EntityUtils.toString(responseEntity) : "";
            int status = response.getStatusLine().getStatusCode();

            if (status != 200) {
                log.warn("imgbb upload failed with status {}: {}", status, body);
                throw new IOException("No se pudo subir la imagen (codigo " + status + "). Intenta nuevamente.");
            }

            JSONObject json = new JSONObject(body);
            if (!json.optBoolean("success")) {
                log.warn("imgbb upload was rejected: {}", body);
                throw new IOException("El servicio de imagenes rechazo el archivo. Prueba con otra imagen.");
            }
            return json.getJSONObject("data").getString("url");
        }
    }
}
