package com.workhelper.api.config;

import lombok.extern.slf4j.Slf4j;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Pattern;

@Slf4j
public class IniConfig {

    // 섹션 -> (키 -> 값), 파일에 적힌 순서 유지
    private final Map<String, Map<String, String>> data = new LinkedHashMap<>();
    private static final Pattern RANGE_KEY = Pattern.compile("RANGE\\d+");
    private static final String[] RANGE_FIELDS = {"RANGEALIAS", "ADDRESS", "LENGTH", "POS", "FORMAT"};

    /**
     * jar 실행 경로의 plc.ini 로드
     */
    public static IniConfig loadFromJarDir(String fileName) throws IOException {
        Path iniPath = getJarDir().resolve(fileName);
        if (!Files.exists(iniPath)) {
            throw new FileNotFoundException("INI 파일 없음: " + iniPath.toAbsolutePath());
        }
        return load(iniPath, StandardCharsets.UTF_8); // 메모장 ANSI 저장이면 Charset.forName("MS949")
    }


    /**
     * 실행 중인 jar가 있는 폴더 (IDE 실행 시에는 classes 폴더 → 작업 디렉터리로 대체)
     */
    public static <URISyntaxException> Path getJarDir() {
        try {
            Path location = Paths.get(IniConfig.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            if (Files.isRegularFile(location)) {           // xxx.jar 로 실행된 경우
                return location.getParent();
            }
        } catch (Exception e) {
            log.error("getJarDir exception :: {}",e);
        }
        return Paths.get(System.getProperty("user.dir")); // IDE 등에서 실행된 경우
    }

    public static IniConfig load(Path path, Charset charset) throws IOException {
        IniConfig ini = new IniConfig();
        String section = "";   // 섹션 없이 시작하는 키는 "" 섹션에 저장
        ini.data.put(section, new LinkedHashMap<>());

        for (String raw : Files.readAllLines(path, charset)) {
            String line = raw.trim();
            if (line.startsWith("\uFEFF")) line = line.substring(1); // UTF-8 BOM 제거
            if (line.isEmpty() || line.startsWith(";") || line.startsWith("#")) continue;

            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.substring(1, line.length() - 1).trim();
                ini.data.computeIfAbsent(section, k -> new LinkedHashMap<>());
                continue;
            }

            int eq = line.indexOf('=');
            if (eq < 0) continue;
            String key = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();

            // 값 뒤 인라인 주석 제거 (예: port = 502 ; 기본포트)
            int c = value.indexOf(" ;");
            if (c >= 0) value = value.substring(0, c).trim();
            // 따옴표 제거
            if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                value = value.substring(1, value.length() - 1);
            }
            ini.data.get(section).put(key, value);
        }
        return ini;
    }

    public String get(String section, String key, String def) {
        Map<String, String> sec = data.get(section);
        return (sec != null && sec.containsKey(key)) ? sec.get(key) : def;
    }

    public String get(String section, String key) {
        return get(section, key, null);
    }

    public int getInt(String section, String key, int def) {
        try {
            return Integer.parseInt(get(section, key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public boolean getBoolean(String section, String key, boolean def) {
        String v = get(section, key);
        if (v == null) return def;
        return v.equalsIgnoreCase("true") || v.equals("1") || v.equalsIgnoreCase("yes");
    }

    public Map<String, String> getSection(String section) {
        return Collections.unmodifiableMap(data.getOrDefault(section, Collections.emptyMap()));
    }

    public Set<String> getSections() {
        return Collections.unmodifiableSet(data.keySet());
    }



/**
 * PLCGROUP 별 RANGE 목록
 * 결과: { "LINE_PLC" : [ {RANGEALIAS, ADDRESS, LENGTH, POS, FORMAT}, ... ], "BARCODE" : [...] }
 */
public Map<String, List<Map<String, String>>> getRangesByGroup() {
    Map<String, List<Map<String, String>>> result = new LinkedHashMap<>();

    for (String section : data.keySet()) {
        Map<String, String> sec = data.get(section);
        String group = sec.get("TAG");
        if (group == null || group.isEmpty()) continue;   // PLC 섹션이 아니면 건너뜀

        // RANGE00, RANGE01 ... 을 번호순으로 정렬
        List<String> rangeKeys = new ArrayList<>();
        for (String key : sec.keySet()) {
            if (RANGE_KEY.matcher(key).matches()) rangeKeys.add(key);
        }
        rangeKeys.sort(Comparator.comparingInt(k -> Integer.parseInt(k.substring(5))));

        // 같은 PLCGROUP이 여러 섹션에 있으면 한 리스트에 이어서 추가
        List<Map<String, String>> list = result.computeIfAbsent(group, k -> new ArrayList<>());

        for (String key : rangeKeys) {
            String[] parts = sec.get(key).split(",", -1);  // -1: 빈 값도 유지
            Map<String, String> range = new LinkedHashMap<>();
            for (int i = 0; i < RANGE_FIELDS.length; i++) {
                range.put(RANGE_FIELDS[i], i < parts.length ? parts[i].trim() : "");
            }
            list.add(range);
        }
    }
    return result;
}


    @Override
    public String toString() {
        return data.toString();
    }
}
