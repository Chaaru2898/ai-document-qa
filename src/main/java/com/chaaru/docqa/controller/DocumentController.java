package com.chaaru.docqa.controller;

import com.chaaru.docqa.dto.Dtos;
import com.chaaru.docqa.service.DocumentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService service;

    public DocumentController(DocumentService service) {
        this.service = service;
    }

    /** Upload a .pdf, .txt, or .md file; it is chunked and embedded for Q&amp;A. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Dtos.DocumentResponse upload(@RequestParam("file") MultipartFile file) {
        return service.upload(file);
    }

    @GetMapping
    public List<Dtos.DocumentResponse> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public Dtos.DocumentResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    /** Ask a question about one document; the answer comes with chunk citations. */
    @PostMapping("/{id}/ask")
    public Dtos.AskResponse ask(@PathVariable Long id, @Valid @RequestBody Dtos.AskRequest request) {
        return service.ask(id, request.question());
    }
}
