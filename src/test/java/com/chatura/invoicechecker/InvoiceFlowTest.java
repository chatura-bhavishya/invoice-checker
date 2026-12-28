package com.chatura.invoicechecker;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import com.chatura.invoicechecker.extraction.ExtractionService;
import com.chatura.invoicechecker.model.Decision;


/** Runs the whole app with a real database in memory. Only the AI's answer is fake. */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:test", "app.gemini.api-key=test"})
@AutoConfigureMockMvc
class InvoiceFlowTest {

    private static final String ANSWER = """
            {"documentCount":1,"vendorName":"%s","invoiceNumber":"%s","invoiceDateText":"20 Nov 2026",
             "invoiceDate":"%s","dueDate":null,"currency":"INR","subtotal":"1,000.00","tax":"180.00","total":"1,180.00",
             "lines":[{"description":"Paper","quantity":"4 boxes","unitPrice":"250.00","amount":"1,000.00"}],"unclearFields":[]}
            """;

    @Autowired private MockMvc mvc;
    @Autowired private InvoiceRepository invoices;
    @SpyBean private ExtractionService extraction;

    private Long upload(String vendor, String number, int differentByte) throws Exception {
        String recent = java.time.LocalDate.now().minusDays(20).toString();
        doReturn(ANSWER.formatted(vendor, number, recent)).when(extraction).read(any(), any());
        byte[] pdf = {'%', 'P', 'D', 'F', '-', (byte) differentByte};
        String url = mvc.perform(multipart("/invoices").file(new MockMultipartFile("file", "a.pdf", "application/pdf", pdf)))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        return Long.valueOf(url.substring(url.lastIndexOf('/') + 1));
    }

    @Test
    void sameInvoiceCannotBeApprovedTwice() throws Exception {
        Long first = upload("Deccan Stationers Pvt Ltd", "DS-77", 1);
        mvc.perform(get("/invoices/" + first)).andExpect(status().isOk())
                .andExpect(content().string(containsString("tag CHECKS_PASSED")))
                .andExpect(content().string(containsString("DS-77")));

        Long copy = upload("DECCAN STATIONERS PRIVATE LIMITED", "ds 77", 2);
        mvc.perform(get("/invoices/" + copy)).andExpect(status().isOk())
                .andExpect(content().string(containsString("tag POSSIBLE_DUPLICATE")));

        mvc.perform(post("/invoices/" + first + "/approve").param("version", version(first)).param("clerk", "Asha").param("note", "Kept this one"))
                .andExpect(flash().attribute("success", "Approved"));
        mvc.perform(post("/invoices/" + copy + "/approve").param("version", version(copy)).param("clerk", "Asha").param("note", "ok"))
                .andExpect(flash().attribute("error", containsString("already approved")));
        assertEquals(Decision.PENDING, invoices.findById(copy).orElseThrow().getDecision());

        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(content().string(containsString("Approved")));
        mvc.perform(get("/invoices/" + first)).andExpect(status().isOk()).andExpect(content().string(containsString("Asha")));
        mvc.perform(get("/approved.csv")).andExpect(content().string(containsString("DS-77")));
    }

    @Test
    void correctionsAreCheckedAgain() throws Exception {
        Long id = upload("Musi Electricals", "ME-9", 3);
        mvc.perform(post("/invoices/" + id + "/save").param("version", version(id))
                        .param("vendorName", "Musi Electricals").param("invoiceNumber", "ME-9").param("currency", "INR")
                        .param("lines[0].description", "Paper").param("lines[0].quantity", "4")
                        .param("lines[0].unitPrice", "250").param("lines[0].amount", "1000")
                        .param("subtotal", "1000").param("tax", "180").param("total", "1810"))
                .andExpect(flash().attribute("success", containsString("Saved")));
        mvc.perform(get("/invoices/" + id)).andExpect(content().string(containsString("the total says 1810")));
        mvc.perform(post("/invoices/" + id + "/approve").param("version", version(id)).param("clerk", "Asha").param("note", ""))
                .andExpect(flash().attribute("error", containsString("Write a note")));
    }

    @Test
    void wrongFileTypeIsRefused() throws Exception {
        mvc.perform(multipart("/invoices").file(new MockMultipartFile("file", "virus.pdf", "application/pdf", "hello".getBytes())))
                .andExpect(flash().attribute("error", containsString("PDF, PNG or JPG")));
    }

    private String version(Long id) {
        return String.valueOf(invoices.findById(id).orElseThrow().getVersion());
    }
}
