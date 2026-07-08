package com.readapp.conversion.writer;

import com.readapp.conversion.model.ConversionOptions;
import com.readapp.conversion.model.ConversionResult;
import com.readapp.conversion.model.TargetFormat;
import com.readapp.document.model.ParsedDocument;

public interface DocumentWriter {

    TargetFormat targetFormat();

    ConversionResult write(ParsedDocument document, ConversionOptions options);
}
