package com.example.myapp.ingest;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Map;

import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.FileSystemResource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class PdfIngestion {

    private final VectorStore vectorStore;

    public PdfIngestion(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @PostMapping("/documents/upload")
    Map<String, String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        var tempFile = Files.createTempFile("upload-", ".pdf");
        try {
            file.transferTo(tempFile);
            var reader = new PagePdfDocumentReader(new FileSystemResource(tempFile));
            var pages = reader.get();
            var chunks = new TokenTextSplitter().split(pages);
            vectorStore.add(chunks);
        } finally {
            Files.deleteIfExists(tempFile);
        }
        return Map.of("status", "ingested");
    }
}
