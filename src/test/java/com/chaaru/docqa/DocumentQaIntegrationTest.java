package com.chaaru.docqa;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DocumentQaIntegrationTest {

    @Autowired
    private MockMvc mvc;

    private final ObjectMapper mapper = new ObjectMapper();

    private static final String HANDBOOK = """
            Company Handbook. Employees receive 20 days of paid vacation per year.
            Vacation requests must be submitted at least two weeks in advance.
            Remote work is allowed up to three days per week with manager approval.
            The refund policy for customers allows returns within 30 days of purchase
            for a full refund to the original payment method. Damaged items are
            replaced free of charge. Support hours are Monday to Friday, 9am to 5pm.
            """;

    @Test
    void uploadTextThenAskReturnsCitedAnswer() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "handbook.txt", "text/plain", HANDBOOK.getBytes());
        MvcResult uploaded = mvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.filename").value("handbook.txt"))
                .andExpect(jsonPath("$.chunkCount").isNumber())
                .andReturn();
        long id = mapper.readTree(uploaded.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/documents/" + id + "/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"How many vacation days do employees receive?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answerMode").value("extractive"))
                .andExpect(jsonPath("$.answer").value(org.hamcrest.Matchers.containsString("20 days")))
                .andExpect(jsonPath("$.citations").isArray())
                .andExpect(jsonPath("$.citations[0].excerpt").exists())
                .andExpect(jsonPath("$.citations[0].score").isNumber());
    }

    @Test
    void uploadPdfThenAskReturnsCitedAnswer() throws Exception {
        byte[] pdf = makePdf("The warranty period for this product is three years from delivery.");
        MockMultipartFile file = new MockMultipartFile(
                "file", "warranty.pdf", "application/pdf", pdf);
        MvcResult uploaded = mvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isCreated())
                .andReturn();
        long id = mapper.readTree(uploaded.getResponse().getContentAsString()).get("id").asLong();

        MvcResult asked = mvc.perform(post("/api/documents/" + id + "/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"How long is the warranty period?\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = mapper.readTree(asked.getResponse().getContentAsString());
        assertTrue(body.get("answer").asText().contains("three years"), body.toString());
        assertTrue(body.get("citations").size() > 0);
    }

    @Test
    void listGetAndDeleteDocument() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.md", "text/markdown", "# Notes\nDeployments happen every Tuesday.".getBytes());
        MvcResult uploaded = mvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isCreated())
                .andReturn();
        long id = mapper.readTree(uploaded.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/documents")).andExpect(status().isOk());
        mvc.perform(get("/api/documents/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filename").value("notes.md"));
        mvc.perform(delete("/api/documents/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/documents/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void unsupportedFileTypeAndBlankQuestionAreRejected() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.png", "image/png", new byte[]{1, 2, 3});
        mvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad_request"));

        mvc.perform(post("/api/documents/999999/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"  \"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/documents/999999/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Anything?\"}"))
                .andExpect(status().isNotFound());
    }

    private byte[] makePdf(String text) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(doc, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(60, 720);
                content.showText(text);
                content.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
