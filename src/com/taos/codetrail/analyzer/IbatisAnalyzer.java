package com.taos.codetrail.analyzer;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.taos.codetrail.model.QueryInfo;

public class IbatisAnalyzer {

	// 쿼리 정의 패턴
	// <select id="쿼리ID" ...>
	// <update id="쿼리ID" ...>
	// <insert id="쿼리ID" ...>
	// <delete id="쿼리ID" ...>
	private static final Pattern QUERY_DEF_PATTERN = Pattern.compile(
		"<(select|update|insert|delete)\\s+id\\s*=\\s*['\"]([^'\"]+)['\"]"
	);

	public List<File> findAllXmlFiles(String xmlDir) {
		List<File> xmlFiles = new ArrayList<>();
		File dir = new File(xmlDir);
		if (dir.exists() && dir.isDirectory()) {
			findXmlFilesRecursive(dir, xmlFiles);
		}
		return xmlFiles;
	}

	private void findXmlFilesRecursive(File dir, List<File> xmlFiles) {
		File[] files = dir.listFiles();
		if (files != null) {
			for (File file : files) {
				if (file.isDirectory()) {
					findXmlFilesRecursive(file, xmlFiles);
				} else if (file.getName().endsWith(".xml")) {
					xmlFiles.add(file);
				}
			}
		}
	}

	public QueryInfo findQueryInfo(String xmlDir, String queryID) {
		List<File> xmlFiles = findAllXmlFiles(xmlDir);
		for (File xmlFile : xmlFiles) {
			int lineNumber = findQueryLineNumber(xmlFile, queryID);
			if (lineNumber > 0) {
				return new QueryInfo(queryID, xmlFile.getAbsolutePath(), lineNumber);
			}
		}
		return null;
	}

	private int findQueryLineNumber(File xmlFile, String queryID) {
		try (BufferedReader reader = new BufferedReader(new FileReader(xmlFile))) {
			String line;
			int lineNumber = 0;
			while ((line = reader.readLine()) != null) {
				lineNumber++;
				Matcher matcher = QUERY_DEF_PATTERN.matcher(line);
				while (matcher.find()) {
					String foundQueryID = matcher.group(2);
					if (foundQueryID.equals(queryID)) {
						return lineNumber;
					}
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return 0;
	}
}
