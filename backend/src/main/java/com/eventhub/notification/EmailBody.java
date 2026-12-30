package com.eventhub.notification;

import org.springframework.web.util.HtmlUtils;

/** Dựng song song bản text và bản HTML; mọi giá trị đều được escape trong bản HTML. */
final class EmailBody {

    static final String QR_CONTENT_ID = "ticket-qr";

    private final StringBuilder text = new StringBuilder();
    private final StringBuilder html = new StringBuilder(
            "<div style=\"font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#1f2933\">");

    EmailBody line(String value) {
        text.append(value).append('\n');
        html.append("<p>").append(escape(value)).append("</p>");
        return this;
    }

    /** Bỏ qua dòng không có giá trị. */
    EmailBody row(String label, String value) {
        if (value == null || value.isBlank()) {
            return this;
        }
        text.append(label).append(": ").append(value).append('\n');
        html.append("<div><b>").append(escape(label)).append(":</b> ").append(escape(value)).append("</div>");
        return this;
    }

    EmailBody link(String label, String url) {
        text.append(label).append(": ").append(url).append('\n');
        html.append("<p><a href=\"").append(escape(url)).append("\">").append(escape(label)).append("</a></p>");
        return this;
    }

    EmailBody qr() {
        text.append("Mã QR đính kèm trong email và có trên trang Vé của tôi.\n");
        html.append("<p><img src=\"cid:").append(QR_CONTENT_ID).append("\" alt=\"Mã QR vé\" width=\"220\"></p>");
        return this;
    }

    String text() {
        return text.toString();
    }

    String html() {
        return html + "</div>";
    }

    private static String escape(String value) {
        return HtmlUtils.htmlEscape(value, "UTF-8");
    }
}
