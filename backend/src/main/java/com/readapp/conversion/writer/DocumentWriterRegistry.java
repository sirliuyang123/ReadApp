package com.readapp.conversion.writer;

import com.readapp.common.exception.BusinessException;
import com.readapp.conversion.model.TargetFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DocumentWriterRegistry {

    private final Map<TargetFormat, DocumentWriter> writers;

    public DocumentWriterRegistry(List<DocumentWriter> writers) {
        this.writers = writers.stream()
                .collect(Collectors.toUnmodifiableMap(DocumentWriter::targetFormat, writer -> writer));
    }

    public DocumentWriter findWriter(TargetFormat targetFormat) {
        DocumentWriter writer = writers.get(targetFormat);
        if (writer == null) {
            throw new BusinessException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "暂不支持输出格式：" + targetFormat);
        }
        return writer;
    }

    public List<TargetFormat> supportedFormats() {
        return writers.keySet().stream().sorted().toList();
    }
}
