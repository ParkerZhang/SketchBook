package com.example.myapp;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PdfUploadTest {

    @LocalServerPort
    private int port;

    @Autowired
    private RestClient.Builder restClientBuilder;

    @Test
    void testPdfUploadAndAsk() throws IOException {
        var rest = restClientBuilder.baseUrl("http://localhost:" + port).build();

        var pdfBytes = createPdf("Markham is a city in Greater Toronto Area, " +
            "most of Asian elite settle in this city.");

        var body = new LinkedMultiValueMap<String, Object>();
        body.add("file", new ByteArrayResource(pdfBytes) {
            @Override
            public String getFilename() { return "markham.pdf"; }
        });

        var ingestResponse = rest.post()
            .uri("/api/documents/upload")
            .contentType(MediaType.MULTIPART_FORM_DATA)
            .body(body)
            .retrieve()
            .body(String.class);
        assertNotNull(ingestResponse);
        assertTrue(ingestResponse.toLowerCase().contains("ingested"));

        var askResponse = rest.post()
            .uri("/api/ask")
            .body(Map.of("question", "Where is Markham?"))
            .retrieve()
            .body(String.class);
        assertNotNull(askResponse);
        assertTrue(askResponse.toLowerCase().contains("toronto"));
    }

    private byte[] createPdf(String text) throws IOException {
        try (var doc = new PDDocument()) {
            var page = new PDPage();
            doc.addPage(page);
            try (var cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText(text);
                cs.endText();
            }
            var baos = new ByteArrayOutputStream();
            doc.save(baos);
            return baos.toByteArray();
        }
    }
}
