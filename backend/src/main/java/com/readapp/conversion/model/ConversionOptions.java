package com.readapp.conversion.model;

public record ConversionOptions(
        boolean generateToc,
        boolean keepImages,
        boolean smartPageBreaks,
        String readerTheme,
        int fontSize,
        String fontFamily
) {
    public static ConversionOptions defaults() {
        return new ConversionOptions(true, true, true, "clean-blue", 18, "\"Microsoft YaHei\", sans-serif");
    }
}
