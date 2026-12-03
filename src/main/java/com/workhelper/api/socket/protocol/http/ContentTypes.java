package com.workhelper.api.socket.protocol.http;

public enum ContentTypes {

    // ===== 기존 =====
    FORM("application/x-www-form-urlencoded"),
    MULTIPARTFORM("multipart/form-data"),
    APPLICATION_JSON("application/json"),

    // 현시점 아래는 미구현
    // ===== application : 데이터/API =====
    APPLICATION_XML("application/xml"),
    APPLICATION_JSON_PATCH("application/json-patch+json"),
    APPLICATION_MERGE_PATCH("application/merge-patch+json"),
    APPLICATION_PROBLEM_JSON("application/problem+json"),
    APPLICATION_PROBLEM_XML("application/problem+xml"),
    APPLICATION_LD_JSON("application/ld+json"),
    APPLICATION_NDJSON("application/x-ndjson"),
    APPLICATION_HAL_JSON("application/hal+json"),
    APPLICATION_GRAPHQL("application/graphql"),
    APPLICATION_GRAPHQL_RESPONSE("application/graphql-response+json"),
    APPLICATION_SOAP_XML("application/soap+xml"),
    APPLICATION_ATOM_XML("application/atom+xml"),
    APPLICATION_RSS_XML("application/rss+xml"),
    APPLICATION_XHTML_XML("application/xhtml+xml"),
    APPLICATION_YAML("application/yaml"),
    APPLICATION_CBOR("application/cbor"),
    APPLICATION_MSGPACK("application/msgpack"),
    APPLICATION_PROTOBUF("application/x-protobuf"),
    APPLICATION_GRPC("application/grpc"),
    APPLICATION_JWT("application/jwt"),
    APPLICATION_JOSE("application/jose"),
    APPLICATION_JWK_SET("application/jwk-set+json"),

    // ===== application : 바이너리/실행 =====
    APPLICATION_OCTET_STREAM("application/octet-stream"),
    APPLICATION_JAVASCRIPT("application/javascript"),
    APPLICATION_WASM("application/wasm"),
    APPLICATION_JAVA_ARCHIVE("application/java-archive"),
    APPLICATION_JAVA_SERIALIZED("application/x-java-serialized-object"),
    APPLICATION_X_SHOCKWAVE_FLASH("application/x-shockwave-flash"),
    APPLICATION_X_SH("application/x-sh"),
    APPLICATION_X_MSDOWNLOAD("application/x-msdownload"),

    // ===== application : 문서 =====
    APPLICATION_PDF("application/pdf"),
    APPLICATION_RTF("application/rtf"),
    APPLICATION_MSWORD("application/msword"),                                                      // .doc
    APPLICATION_DOCX("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),    // .docx
    APPLICATION_MS_EXCEL("application/vnd.ms-excel"),                                              // .xls
    APPLICATION_XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),         // .xlsx
    APPLICATION_MS_POWERPOINT("application/vnd.ms-powerpoint"),                                    // .ppt
    APPLICATION_PPTX("application/vnd.openxmlformats-officedocument.presentationml.presentation"), // .pptx
    APPLICATION_HWP("application/x-hwp"),                                                          // 한글 .hwp
    APPLICATION_HWPX("application/haansofthwpx"),                                                  // 한글 .hwpx
    APPLICATION_ODT("application/vnd.oasis.opendocument.text"),
    APPLICATION_ODS("application/vnd.oasis.opendocument.spreadsheet"),
    APPLICATION_ODP("application/vnd.oasis.opendocument.presentation"),
    APPLICATION_EPUB("application/epub+zip"),
    APPLICATION_POSTSCRIPT("application/postscript"),

    // ===== application : 압축 =====
    APPLICATION_ZIP("application/zip"),
    APPLICATION_GZIP("application/gzip"),
    APPLICATION_X_TAR("application/x-tar"),
    APPLICATION_X_7Z("application/x-7z-compressed"),
    APPLICATION_X_RAR("application/vnd.rar"),
    APPLICATION_X_BZIP2("application/x-bzip2"),
    APPLICATION_X_XZ("application/x-xz"),
    APPLICATION_ZSTD("application/zstd"),

    // ===== application : 기타 =====
    APPLICATION_SQL("application/sql"),
    APPLICATION_X_X509_CA_CERT("application/x-x509-ca-cert"),
    APPLICATION_PKCS12("application/x-pkcs12"),
    APPLICATION_PKIX_CERT("application/pkix-cert"),
    APPLICATION_MANIFEST_JSON("application/manifest+json"),
    APPLICATION_VND_API_JSON("application/vnd.api+json"),
    APPLICATION_X_NDJSON_SEQ("application/json-seq"),

    // ===== text =====
    TEXT_PLAIN("text/plain"),
    TEXT_HTML("text/html"),
    TEXT_CSS("text/css"),
    TEXT_CSV("text/csv"),
    TEXT_TSV("text/tab-separated-values"),
    TEXT_XML("text/xml"),
    TEXT_JAVASCRIPT("text/javascript"),
    TEXT_MARKDOWN("text/markdown"),
    TEXT_EVENT_STREAM("text/event-stream"),   // SSE
    TEXT_CALENDAR("text/calendar"),
    TEXT_VCARD("text/vcard"),
    TEXT_RICHTEXT("text/richtext"),
    TEXT_YAML("text/yaml"),

    // ===== image =====
    IMAGE_JPEG("image/jpeg"),
    IMAGE_PNG("image/png"),
    IMAGE_GIF("image/gif"),
    IMAGE_BMP("image/bmp"),
    IMAGE_WEBP("image/webp"),
    IMAGE_SVG_XML("image/svg+xml"),
    IMAGE_TIFF("image/tiff"),
    IMAGE_ICO("image/x-icon"),
    IMAGE_VND_MICROSOFT_ICON("image/vnd.microsoft.icon"),
    IMAGE_AVIF("image/avif"),
    IMAGE_HEIC("image/heic"),
    IMAGE_HEIF("image/heif"),
    IMAGE_APNG("image/apng"),

    // ===== audio =====
    AUDIO_MPEG("audio/mpeg"),        // mp3
    AUDIO_MP4("audio/mp4"),          // m4a
    AUDIO_AAC("audio/aac"),
    AUDIO_WAV("audio/wav"),
    AUDIO_X_WAV("audio/x-wav"),
    AUDIO_OGG("audio/ogg"),
    AUDIO_WEBM("audio/webm"),
    AUDIO_FLAC("audio/flac"),
    AUDIO_MIDI("audio/midi"),
    AUDIO_OPUS("audio/opus"),
    AUDIO_3GPP("audio/3gpp"),

    // ===== video =====
    VIDEO_MP4("video/mp4"),
    VIDEO_MPEG("video/mpeg"),
    VIDEO_WEBM("video/webm"),
    VIDEO_OGG("video/ogg"),
    VIDEO_QUICKTIME("video/quicktime"),     // mov
    VIDEO_X_MSVIDEO("video/x-msvideo"),     // avi
    VIDEO_X_MS_WMV("video/x-ms-wmv"),
    VIDEO_X_FLV("video/x-flv"),
    VIDEO_X_MATROSKA("video/x-matroska"),   // mkv
    VIDEO_3GPP("video/3gpp"),
    VIDEO_MP2T("video/mp2t"),               // ts
    APPLICATION_VND_APPLE_MPEGURL("application/vnd.apple.mpegurl"), // m3u8 (HLS)
    APPLICATION_DASH_XML("application/dash+xml"),                   // mpd (DASH)

    // ===== font =====
    FONT_TTF("font/ttf"),
    FONT_OTF("font/otf"),
    FONT_WOFF("font/woff"),
    FONT_WOFF2("font/woff2"),
    APPLICATION_VND_MS_FONTOBJECT("application/vnd.ms-fontobject"), // eot

    // ===== multipart =====
    MULTIPART_MIXED("multipart/mixed"),
    MULTIPART_ALTERNATIVE("multipart/alternative"),
    MULTIPART_RELATED("multipart/related"),
    MULTIPART_BYTERANGES("multipart/byteranges"),
    MULTIPART_X_MIXED_REPLACE("multipart/x-mixed-replace"),  // MJPEG 스트림

    // ===== message =====
    MESSAGE_RFC822("message/rfc822"),   // eml
    MESSAGE_HTTP("message/http"),

    // ===== model (3D) =====
    MODEL_GLTF_JSON("model/gltf+json"),
    MODEL_GLTF_BINARY("model/gltf-binary"),
    MODEL_STL("model/stl"),
    MODEL_OBJ("model/obj"),

    // ===== 와일드카드 (Accept 헤더용) =====
    ALL("*/*"),
    TEXT_ALL("text/*"),
    IMAGE_ALL("image/*"),
    AUDIO_ALL("audio/*"),
    VIDEO_ALL("video/*"),
    APPLICATION_ALL("application/*");

    private final String value;

    ContentTypes(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    /** charset 붙인 값: "application/json; charset=UTF-8" */
    public String withCharset(String charset) {
        return value + "; charset=" + charset;
    }

    @Override
    public String toString() {
        return value;
    }

    /** "application/json; charset=UTF-8" → APPLICATION_JSON (없으면 null) */
    public static ContentTypes fromValue(String s) {
        if (s == null) return null;
        String v = s.split(";")[0].trim();
        for (ContentTypes t : values()) {
            if (t.value.equalsIgnoreCase(v)) return t;
        }
        return null;
    }
}
//    ContentTypes ct = ContentTypes.APPLICATION_JSON;
//
//    ct.getValue();   // "application/json"
//    ct.name();       // "APPLICATION_JSON"  (상수 이름은 그대로)
//    "" + ct;         // "application/json"  (toString 재정의 덕분)
//
//    conn.setRequestProperty("Content-Type", ContentTypes.FORM.getValue());
//
//    ContentTypes.fromValue("application/json; charset=UTF-8");  // APPLICATION_JSON
//    ContentTypes.valueOf("FORM");                               // FORM (상수 이름으로 찾기)