package com.exam.excel;

import cn.hutool.json.JSONUtil;
import com.exam.entity.KnowledgePoint;
import com.exam.entity.Question;
import com.exam.service.KnowledgePointService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 题库 Excel 导入 / 导出工具。
 *
 * <p>模板列顺序：题干、题型、难度、知识点、分值、选项 A~F、答案、解析。</p>
 *
 * @author exam
 */
@Component
@RequiredArgsConstructor
public class QuestionExcelService {

    /** 选项起始列 */
    private static final int OPTION_START_COL = 5;
    /** 选项数量（A~F） */
    private static final int OPTION_COUNT = 6;
    /** 答案列 */
    private static final int ANSWER_COL = OPTION_START_COL + OPTION_COUNT;
    /** 解析列 */
    private static final int ANALYSIS_COL = ANSWER_COL + 1;

    private final KnowledgePointService knowledgePointService;

    /**
     * 解析结果：成功解析的题目 + 失败原因。
     */
    public record ImportResult(List<Question> questions, List<String> errors) {
    }

    /**
     * 生成导入模板（含示例数据）。
     */
    public byte[] buildTemplate() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("题库导入");
            writeHeader(workbook, sheet);

            String[] single = {"Java 中用于声明常量的关键字是？", "单选题", "1", "Java 基础", "5",
                    "final", "static", "abstract", "volatile", "", "", "A", ""};
            String[] multiple = {"下列属于关系型数据库的有？", "多选题", "2", "数据库原理", "10",
                    "MySQL", "Redis", "PostgreSQL", "MongoDB", "", "", "A,C", ""};
            String[] subjective = {"请简述面向对象编程的三大特性。", "简答题", "3", "Java 基础", "15",
                    "", "", "", "", "", "", "封装、继承、多态", "分别从复用、扩展、多态性角度说明"};
            writeRow(sheet, 1, single);
            writeRow(sheet, 2, multiple);
            writeRow(sheet, 3, subjective);

            for (int i = 0; i < ANSWER_COL + 2; i++) {
                sheet.setColumnWidth(i, i == 0 ? 12000 : 4000);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("生成题库模板失败", e);
        }
    }

    /**
     * 导出题目为 Excel。
     *
     * @param questions      题目列表
     * @param knowledgeNames 知识点 id -> 名称
     */
    public byte[] export(List<Question> questions, Map<Long, String> knowledgeNames) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("题库");
            writeHeader(workbook, sheet);
            int rowIndex = 1;
            for (Question q : questions) {
                Map<String, String> optionMap = parseOptions(q.getOptions());
                String[] values = new String[ANSWER_COL + 2];
                values[0] = q.getTitle();
                values[1] = typeName(q.getQuestionType());
                values[2] = String.valueOf(q.getDifficulty() == null ? "" : q.getDifficulty());
                values[3] = q.getKnowledgeId() == null ? "" : knowledgeNames.getOrDefault(q.getKnowledgeId(), "");
                values[4] = q.getScore() == null ? "" : q.getScore().stripTrailingZeros().toPlainString();
                for (int i = 0; i < OPTION_COUNT; i++) {
                    String key = String.valueOf((char) ('A' + i));
                    values[OPTION_START_COL + i] = optionMap.getOrDefault(key, "");
                }
                values[ANSWER_COL] = displayAnswer(q.getStandardAnswer());
                values[ANALYSIS_COL] = "";
                writeRow(sheet, rowIndex++, values);
            }
            for (int i = 0; i < ANSWER_COL + 2; i++) {
                sheet.setColumnWidth(i, i == 0 ? 12000 : 4000);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("导出题库失败", e);
        }
    }

    /**
     * 解析上传的 Excel。
     */
    public ImportResult parse(MultipartFile file) {
        List<Question> questions = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Map<String, KnowledgePoint> knowledgeCache = new HashMap<>();
        knowledgePointService.list().forEach(kp -> knowledgeCache.put(kp.getName(), kp));

        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                String title = cell(row, 0, formatter);
                if (isBlank(title)) {
                    continue;
                }
                try {
                    Question question = parseRow(row, formatter, knowledgeCache);
                    if (question != null) {
                        questions.add(question);
                    }
                } catch (Exception ex) {
                    errors.add("第 " + (r + 1) + " 行：" + ex.getMessage());
                }
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Excel 解析失败，请使用导入模板：" + e.getMessage());
        }
        return new ImportResult(questions, errors);
    }

    /**
     * 解析单行数据。
     */
    private Question parseRow(Row row, DataFormatter formatter, Map<String, KnowledgePoint> knowledgeCache) {
        String title = cell(row, 0, formatter);
        if (isBlank(title)) {
            return null;
        }
        Integer type = parseType(cell(row, 1, formatter));
        if (type == null) {
            throw new IllegalArgumentException("题型无法识别（应为 单选/多选/简答 或 1/2/3）");
        }
        int difficulty = parseDifficulty(cell(row, 2, formatter));
        String knowledgeName = cell(row, 3, formatter);
        BigDecimal score = parseScore(cell(row, 4, formatter), type);
        String answer = cell(row, ANSWER_COL, formatter);
        String analysis = cell(row, ANALYSIS_COL, formatter);

        Question question = new Question();
        question.setTitle(title.trim());
        question.setQuestionType(type);
        question.setDifficulty(difficulty);
        question.setScore(score);
        question.setKnowledgeId(resolveKnowledgeId(knowledgeName, difficulty, knowledgeCache));

        if (type == 3) {
            if (isBlank(answer)) {
                throw new IllegalArgumentException("简答题参考答案不能为空");
            }
            String standard = answer.trim();
            if (!isBlank(analysis)) {
                standard = standard + "\n\n【解析】" + analysis.trim();
            }
            question.setStandardAnswer(standard);
            question.setOptions(null);
        } else {
            List<Map<String, String>> options = new ArrayList<>();
            for (int i = 0; i < OPTION_COUNT; i++) {
                String text = cell(row, OPTION_START_COL + i, formatter);
                if (!isBlank(text)) {
                    options.add(Map.of("key", String.valueOf((char) ('A' + i)), "text", text.trim()));
                }
            }
            if (options.size() < 2) {
                throw new IllegalArgumentException("客观题至少需要 2 个选项");
            }
            if (isBlank(answer)) {
                throw new IllegalArgumentException("客观题参考答案不能为空");
            }
            List<String> keys = parseAnswerKeys(answer);
            if (keys.isEmpty()) {
                throw new IllegalArgumentException("参考答案无法识别");
            }
            if (type == 1 && keys.size() != 1) {
                throw new IllegalArgumentException("单选题答案只能有一个选项");
            }
            question.setOptions(JSONUtil.toJsonStr(options));
            question.setStandardAnswer(type == 1 ? keys.get(0) : JSONUtil.toJsonStr(keys));
        }
        return question;
    }

    /**
     * 知识点按名称匹配，不存在时自动创建。
     */
    private Long resolveKnowledgeId(String name, int difficulty, Map<String, KnowledgePoint> cache) {
        if (isBlank(name)) {
            return null;
        }
        String key = name.trim();
        KnowledgePoint existed = cache.get(key);
        if (existed != null) {
            return existed.getId();
        }
        KnowledgePoint kp = new KnowledgePoint();
        kp.setName(key);
        kp.setDifficulty(difficulty);
        knowledgePointService.save(kp);
        cache.put(key, kp);
        return kp.getId();
    }

    private static Integer parseType(String value) {
        if (isBlank(value)) {
            return null;
        }
        String v = value.trim();
        return switch (v) {
            case "1", "单选", "单选题", "single" -> 1;
            case "2", "多选", "多选题", "multiple" -> 2;
            case "3", "简答", "简答题", "subjective" -> 3;
            default -> null;
        };
    }

    private static int parseDifficulty(String value) {
        try {
            int d = Integer.parseInt(value.trim());
            return Math.min(5, Math.max(1, d));
        } catch (Exception e) {
            return 3;
        }
    }

    private static BigDecimal parseScore(String value, int type) {
        try {
            BigDecimal score = new BigDecimal(value.trim());
            return score.compareTo(BigDecimal.ZERO) > 0 ? score : defaultScore(type);
        } catch (Exception e) {
            return defaultScore(type);
        }
    }

    private static BigDecimal defaultScore(int type) {
        return switch (type) {
            case 1 -> BigDecimal.valueOf(5);
            case 2 -> BigDecimal.valueOf(10);
            default -> BigDecimal.valueOf(15);
        };
    }

    private static List<String> parseAnswerKeys(String answer) {
        String normalized = answer.trim().toUpperCase();
        List<String> keys = new ArrayList<>();
        String[] parts = normalized.split("[,，、;；/\\s]+");
        if (parts.length > 1) {
            for (String p : parts) {
                if (!p.isBlank()) {
                    keys.add(p.trim());
                }
            }
            return keys;
        }
        // 兼容「AC」这种连写多选答案
        if (normalized.matches("[A-F]+") && normalized.length() > 1) {
            for (char c : normalized.toCharArray()) {
                keys.add(String.valueOf(c));
            }
        } else {
            keys.add(normalized);
        }
        return keys;
    }

    private static Map<String, String> parseOptions(String optionsJson) {
        Map<String, String> map = new LinkedHashMap<>();
        if (isBlank(optionsJson)) {
            return map;
        }
        try {
            List<?> list = JSONUtil.toList(optionsJson, Map.class);
            for (Object item : list) {
                if (item instanceof Map<?, ?> m) {
                    Object key = m.get("key");
                    Object text = m.get("text");
                    if (key != null) {
                        map.put(String.valueOf(key), Objects.toString(text, ""));
                    }
                }
            }
        } catch (Exception ignored) {
            // 非 JSON 选项原样忽略
        }
        return map;
    }

    private static String displayAnswer(String standardAnswer) {
        if (isBlank(standardAnswer)) {
            return "";
        }
        if (standardAnswer.startsWith("[")) {
            try {
                List<?> list = JSONUtil.toList(standardAnswer, Object.class);
                return list.stream().map(String::valueOf).reduce((a, b) -> a + "," + b).orElse("");
            } catch (Exception ignored) {
                return standardAnswer;
            }
        }
        return standardAnswer;
    }

    private static String typeName(Integer type) {
        if (type == null) {
            return "";
        }
        return switch (type) {
            case 1 -> "单选题";
            case 2 -> "多选题";
            case 3 -> "简答题";
            default -> String.valueOf(type);
        };
    }

    private static void writeHeader(Workbook workbook, Sheet sheet) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        String[] headers = {"题干", "题型", "难度", "知识点", "分值", "选项A", "选项B", "选项C",
                "选项D", "选项E", "选项F", "答案", "解析"};
        Row row = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(style);
        }
    }

    private static void writeRow(Sheet sheet, int rowIndex, String[] values) {
        Row row = sheet.createRow(rowIndex);
        for (int i = 0; i < values.length; i++) {
            row.createCell(i).setCellValue(values[i] == null ? "" : values[i]);
        }
    }

    private static String cell(Row row, int index, DataFormatter formatter) {
        Cell cell = row.getCell(index);
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
