package com.github.dc.utils;

import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** 运行 main 验证稀疏工作表的回调顺序、行号及行内容。 */
public class SAXExcelParserMissingRowsTest {
    public static void main(String[] args) throws Exception {
        List<String> failures = new ArrayList<>();
        List<Integer> sparse = Arrays.asList(1, 5);
        checkRows(failures, sparse, null, 2, 3, 4, 5);
        checkRows(failures, sparse, 0, 1, 2, 3, 4, 5);
        checkRows(failures, sparse, 3, 4, 5);
        checkRows(failures, sparse, 4, 5);
        checkRows(failures, sparse, 5);
        checkRows(failures, Arrays.asList(1, 2, 3), null, 2, 3);
        checkRows(failures, Arrays.asList(1, 3), null, 2, 3);
        checkRows(failures, Arrays.asList(1, 4, 7, 8), null, 2, 3, 4, 5, 6, 7, 8);
        if (!failures.isEmpty()) {
            throw new AssertionError(String.join("\n", failures));
        }
    }

    // 行号从 1 开始；beginRowNum 为 null 时使用解析器默认值。
    private static void checkRows(List<String> failures, List<Integer> present, Integer beginRowNum,
                                  Integer... expected) throws Exception {
        Path file = Files.createTempFile("sparse-rows-", ".xlsx");
        try {
            try (XSSFWorkbook workbook = new XSSFWorkbook(); OutputStream out = Files.newOutputStream(file)) {
                XSSFSheet sheet = workbook.createSheet();
                for (int row : present) {
                    sheet.createRow(row - 1).createCell(0).setCellValue("row " + row);
                }
                workbook.write(out);
            }

            SAXExcelParser parser = SAXExcelParser.start().file(file.toFile());
            if (beginRowNum != null) {
                parser.beginRowNum(beginRowNum);
            }
            List<Integer> actual = new ArrayList<>();
            parser.run((sheet, row, cells) -> {
                List<String> values = present.contains(row) ? Collections.singletonList("row " + row) : Collections.emptyList();
                if (sheet != 1 || !values.equals(cells)) {
                    throw new AssertionError("sheet=" + sheet + ", row=" + row + ", cells=" + cells);
                }
                actual.add(row);
            });
            String scenario = "rows=" + present + ", beginRowNum=" + (beginRowNum == null ? "default" : beginRowNum);
            if (!Arrays.asList(expected).equals(actual)) {
                failures.add(scenario + ": expected " + Arrays.toString(expected) + ", got " + actual);
            } else {
                System.out.println("PASS " + scenario + ": " + actual);
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
