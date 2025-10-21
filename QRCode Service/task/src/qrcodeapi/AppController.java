package qrcodeapi;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api")
public class AppController {

    @GetMapping("/health")
    public ResponseEntity healthStatus() {
        return ResponseEntity.status(HttpStatus.OK).body("OK");
    }

    @GetMapping(value = "/qrcode")
    public ResponseEntity<?> qrCode(@RequestParam String contents, @RequestParam(defaultValue = "250") Integer size,
                                    @RequestParam(defaultValue = "png") String type,
                                    @RequestParam(defaultValue = "L") String correction) throws IOException {

        if (contents == null || contents.trim().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",
                    "Contents cannot be null or blank"));
        }

        if (size < 150 || size > 350) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",
                    "Image size must be between 150 and 350 pixels"));
        }

        List<String> validCorrections = Arrays.asList("L", "M", "Q", "H");
        if (!validCorrections.contains(correction.toUpperCase())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",
                    "Permitted error correction levels are L, M, Q, H"));
        }

        List<String> validTypes = Arrays.asList("png", "jpeg", "gif");
        if (!validTypes.contains(type.toLowerCase())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",
                    "Only png, jpeg and gif image types are supported"));
        }

        try {
            ErrorCorrectionLevel level = switch (correction.toUpperCase()) {
                case "L" -> ErrorCorrectionLevel.L;
                case "M" -> ErrorCorrectionLevel.M;
                case "Q" -> ErrorCorrectionLevel.Q;
                case "H" -> ErrorCorrectionLevel.H;
                default -> ErrorCorrectionLevel.L;
            };
            Map<EncodeHintType, Object> hints = Map.of(EncodeHintType.ERROR_CORRECTION, level);

                QRCodeWriter qrCodeWriter = new QRCodeWriter();
                BitMatrix bitMatrix = qrCodeWriter.encode(contents, BarcodeFormat.QR_CODE, size, size,hints);
                BufferedImage image = MatrixToImageWriter.toBufferedImage(bitMatrix);

                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                    ImageIO.write(image, type.toLowerCase(), baos);
                    byte[] imageBytes = baos.toByteArray();

                    MediaType contentType = switch (type.toLowerCase()) {
                        case "jpeg" -> MediaType.IMAGE_JPEG;
                        case "png" -> MediaType.IMAGE_PNG;
                        case "gif" -> MediaType.IMAGE_GIF;
                        default -> MediaType.IMAGE_PNG;
                    };
                    return ResponseEntity.ok()
                            .contentType(contentType)
                            .body(imageBytes);
                }
        }catch (WriterException e) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(Map.of("error", "Failed to generate QR code"));
        }
    }
}