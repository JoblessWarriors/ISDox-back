package com.isdox.back.clients.ai;

import com.isdox.back.clients.ai.dto.AiProcessingResult;
import org.springframework.web.multipart.MultipartFile;

public interface AiService {
    AiProcessingResult processDocumentAndExtractData(MultipartFile file);
}
