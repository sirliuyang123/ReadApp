package com.readapp.conversion.writer;

import org.springframework.web.util.HtmlUtils;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class MarkdownHtmlRenderer {

    private static final Pattern HEADING = Pattern.compile("^(#{1,6})\\s+(.+)$");
    private static final Pattern UNORDERED = Pattern.compile("^(?:[-+*]|•)\\s*(.+)$");
    private static final Pattern ORDERED = Pattern.compile("^(\\d{1,4})[.)]\\s+(.+)$");
    private static final Pattern BLOCKQUOTE = Pattern.compile("^>\\s*(.+)$");
    private static final Pattern FENCE = Pattern.compile("^(?:```|~~~)\\s*(.*)$");
    private static final Pattern HORIZONTAL_RULE = Pattern.compile("^(?:-{3,}|_{3,}|\\*{3,})$");

    private MarkdownHtmlRenderer() {
    }

    static String renderBlocks(List<String> blocks, boolean keepTogether) {
        StringBuilder html = new StringBuilder();
        boolean unorderedOpen = false;
        boolean orderedOpen = false;
        boolean preOpen = false;

        for (String block : blocks) {
            String value = block == null ? "" : block.strip();
            if (value.isBlank()) {
                continue;
            }

            Matcher fence = FENCE.matcher(value);
            if (fence.matches()) {
                closeLists(html, unorderedOpen, orderedOpen);
                unorderedOpen = false;
                orderedOpen = false;
                if (preOpen) {
                    html.append("</code></pre>\n");
                } else {
                    html.append("<pre").append(keepClass(keepTogether)).append("><code>");
                }
                preOpen = !preOpen;
                continue;
            }

            if (preOpen) {
                html.append(HtmlUtils.htmlEscape(value)).append('\n');
                continue;
            }

            Matcher unordered = UNORDERED.matcher(value);
            if (unordered.matches() && !HORIZONTAL_RULE.matcher(value).matches()) {
                if (orderedOpen) {
                    html.append("</ol>\n");
                    orderedOpen = false;
                }
                if (!unorderedOpen) {
                    html.append("<ul").append(keepClass(keepTogether)).append(">\n");
                    unorderedOpen = true;
                }
                html.append("<li>").append(renderInline(unordered.group(1))).append("</li>\n");
                continue;
            }

            closeLists(html, unorderedOpen, orderedOpen);
            unorderedOpen = false;
            orderedOpen = false;

            Matcher heading = HEADING.matcher(value);
            if (heading.matches()) {
                int level = Math.min(6, heading.group(1).length() + 1);
                html.append("<h").append(level).append(keepClass(keepTogether)).append(">")
                        .append(renderInline(heading.group(2)))
                        .append("</h").append(level).append(">\n");
                continue;
            }

            Matcher ordered = ORDERED.matcher(value);
            if (ordered.matches()) {
                html.append("<p class=\"numbered-item")
                        .append(keepTogether ? " keep" : "")
                        .append("\"><strong>")
                        .append(HtmlUtils.htmlEscape(ordered.group(1))).append(".</strong> ")
                        .append(renderInline(ordered.group(2)))
                        .append("</p>\n");
                continue;
            }

            Matcher quote = BLOCKQUOTE.matcher(value);
            if (quote.matches()) {
                html.append("<blockquote").append(keepClass(keepTogether)).append(">")
                        .append(renderInline(quote.group(1)))
                        .append("</blockquote>\n");
                continue;
            }

            if (HORIZONTAL_RULE.matcher(value).matches()) {
                html.append("<hr />\n");
                continue;
            }

            html.append("<p").append(keepClass(keepTogether)).append(">")
                    .append(renderInline(value))
                    .append("</p>\n");
        }

        closeLists(html, unorderedOpen, orderedOpen);
        if (preOpen) {
            html.append("</code></pre>\n");
        }
        return html.toString();
    }

    private static void closeLists(StringBuilder html, boolean unorderedOpen, boolean orderedOpen) {
        if (unorderedOpen) {
            html.append("</ul>\n");
        }
        if (orderedOpen) {
            html.append("</ol>\n");
        }
    }

    private static String keepClass(boolean keepTogether) {
        return keepTogether ? " class=\"keep\"" : "";
    }

    private static String renderInline(String value) {
        String html = HtmlUtils.htmlEscape(value);
        html = html.replaceAll("\\*\\*(.+?)\\*\\*", "<strong>$1</strong>");
        html = html.replaceAll("__(.+?)__", "<strong>$1</strong>");
        html = html.replaceAll("`([^`]+?)`", "<code>$1</code>");
        html = html.replaceAll("\\[(.+?)]\\((https?://[^\\s)]+)\\)", "<a href=\"$2\">$1</a>");
        html = html.replaceAll("\\*(\\S[^*]*?)\\*", "<em>$1</em>");
        html = html.replaceAll("_(\\S[^_]*?)_", "<em>$1</em>");
        return html;
    }
}
