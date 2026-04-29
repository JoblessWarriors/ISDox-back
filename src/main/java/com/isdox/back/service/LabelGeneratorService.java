package com.isdox.back.service;

import com.isdox.back.domain.Dossier;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class LabelGeneratorService {

    private static final float MARGIN = 50f;
    private static final float LABEL_WIDTH = 200f;
    private static final float LABEL_HEIGHT = 150f;
    private static final float SPACING = 20f;
    private static final int LABELS_PER_ROW = 2;
    private static final int LABELS_PER_COL = 4;
    private static final int LABELS_PER_PAGE = LABELS_PER_ROW * LABELS_PER_COL;

    public byte[] generateLabels(List<Dossier> dossiers) {
        log.info("Generating PDF labels for {} dossiers", dossiers.size());

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            int dossierIndex = 0;
            while (dossierIndex < dossiers.size()) {
                PDPage page = new PDPage(PDRectangle.A4);
                document.addPage(page);

                try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                    int labelsOnThisPage = Math.min(LABELS_PER_PAGE, dossiers.size() - dossierIndex);

                    for (int i = 0; i < labelsOnThisPage; i++) {
                        Dossier dossier = dossiers.get(dossierIndex++);
                        int row = i / LABELS_PER_ROW;
                        int col = i % LABELS_PER_ROW;

                        float x = MARGIN + col * (LABEL_WIDTH + SPACING);
                        float y = PDRectangle.A4.getHeight() - MARGIN - LABEL_HEIGHT - row * (LABEL_HEIGHT + SPACING);

                        drawLabel(contentStream, fontBold, fontRegular, x, y, dossier);
                    }
                }
            }

            document.save(baos);
            return baos.toByteArray();

        } catch (IOException e) {
            log.error("Error generating PDF labels", e);
            throw new RuntimeException("Failed to generate PDF labels", e);
        }
    }

    private void drawLabel(PDPageContentStream contentStream, PDType1Font fontBold, PDType1Font fontRegular, float x, float y, Dossier dossier) throws IOException {
        contentStream.setLineWidth(1f);
        contentStream.addRect(x, y, LABEL_WIDTH, LABEL_HEIGHT);
        contentStream.stroke();

        Map<String, String> tags = dossier.getDigitalTags();
        if (tags == null) {
            tags = Collections.emptyMap();
        }

        float textX = x + 10f;
        float textY = y + LABEL_HEIGHT - 20f;
        float lineHeight = 15f;

        writeTextLine(contentStream, fontBold, fontRegular, textX, textY, "Institution: ", tags.getOrDefault("Institution Name", "N/A"));
        textY -= lineHeight;
        writeTextLine(contentStream, fontBold, fontRegular, textX, textY, "Department: ", tags.getOrDefault("Department Code", "N/A"));
        textY -= lineHeight;
        writeTextLine(contentStream, fontBold, fontRegular, textX, textY, "Doc Type: ", tags.getOrDefault("Document Type Name", "N/A"));
        textY -= lineHeight;
        writeTextLine(contentStream, fontBold, fontRegular, textX, textY, "Reg. Year: ", tags.getOrDefault("Registration Year", "N/A"));
        textY -= lineHeight;
        writeTextLine(contentStream, fontBold, fontRegular, textX, textY, "Retention Date: ", tags.getOrDefault("Retention Date", "N/A"));
    }

    private void writeTextLine(PDPageContentStream contentStream, PDType1Font fontBold, PDType1Font fontRegular, float x, float y, String label, String value) throws IOException {
        contentStream.beginText();
        contentStream.setFont(fontBold, 10);
        contentStream.newLineAtOffset(x, y);
        contentStream.showText(label != null ? label : "");
        
        contentStream.setFont(fontRegular, 10);
        String safeValue = (value != null ? value : "").replaceAll("[\\p{Cntrl}\\p{Cc}\\p{Cf}\\p{Co}\\p{Cn}]", "");
        safeValue = java.text.Normalizer.normalize(safeValue, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");

        contentStream.showText(safeValue);
        contentStream.endText();
    }
}