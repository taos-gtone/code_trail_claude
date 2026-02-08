package com.taos.codetrail.analyzer;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.taos.codetrail.model.JavaMethodInfo;

public class JavaAnalyzer {

	// iBatis 쿼리 호출 패턴
	// MDaoUtilSingle.getData("쿼리ID", ...)
	// MDaoUtilSingle.setData("쿼리ID", ...)
	// MDao.getData("쿼리ID", ...)
	private static final Pattern QUERY_PATTERN = Pattern.compile(
		"(?:MDaoUtilSingle|MDao)\\.(?:getData|getList|setData|insert|update|delete)\\s*\\(\\s*['\"]([^'\"]+)['\"]"
	);

	// 쿼리 ID 변수 할당 패턴
	// sqlID = "쿼리ID";
	// String sqlID = "쿼리ID";
	private static final Pattern QUERY_VAR_PATTERN = Pattern.compile(
		"(?:String\\s+)?(\\w+)\\s*=\\s*['\"]([^'\"]+)['\"]"
	);

	// 쿼리 호출 (변수 사용) 패턴
	// MDaoUtilSingle.getData(sqlID, ...)
	private static final Pattern QUERY_VAR_CALL_PATTERN = Pattern.compile(
		"(?:MDaoUtilSingle|MDao)\\.(?:getData|getList|setData|insert|update|delete)\\s*\\(\\s*(\\w+)\\s*[,)]"
	);

	// 메소드 패턴 (간단한 버전)
	// 접근 제어자 + 리턴타입 + 메소드명 + 파라미터
	private static final Pattern METHOD_PATTERN = Pattern.compile(
		"(?:public|private|protected)\\s+\\w+\\s+(\\w+)\\s*\\([^)]*\\)"
	);

	public File findJavaFile(String javaDir, String classID) {
		// classID는 보통 패키지 경로를 포함할 수 있음
		// 예: "com.example.MyClass" 또는 "MyClass"
		File dir = new File(javaDir);
		List<File> candidates = new ArrayList<>();
		findJavaFileRecursive(dir, classID, candidates);

		// 가장 일치하는 파일 반환
		if (!candidates.isEmpty()) {
			return candidates.get(0);
		}
		return null;
	}

	private void findJavaFileRecursive(File dir, String classID, List<File> candidates) {
		File[] files = dir.listFiles();
		if (files != null) {
			for (File file : files) {
				if (file.isDirectory()) {
					findJavaFileRecursive(file, classID, candidates);
				} else if (file.getName().endsWith(".java")) {
					// 파일명이나 경로에 classID가 포함되어 있는지 확인
					String fileName = file.getName().replace(".java", "");
					if (fileName.equals(classID) || fileName.contains(classID) || classID.contains(fileName)) {
						candidates.add(file);
					}
				}
			}
		}
	}

	public JavaMethodInfo findMainMethod(File javaFile) {
		// 파일에서 첫 번째 public 메소드를 찾음 (간단한 구현)
		try (BufferedReader reader = new BufferedReader(new FileReader(javaFile))) {
			String line;
			int lineNumber = 0;
			while ((line = reader.readLine()) != null) {
				lineNumber++;
				Matcher matcher = METHOD_PATTERN.matcher(line);
				if (matcher.find()) {
					String methodName = matcher.group(1);
					String className = javaFile.getName().replace(".java", "");
					JavaMethodInfo methodInfo = new JavaMethodInfo(className, methodName, lineNumber);
					return methodInfo;
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return null;
	}

	// 특정 메소드 찾기
	public JavaMethodInfo findMethod(File javaFile, String targetMethodName) {
		if (targetMethodName == null) {
			return findMainMethod(javaFile);
		}

		try (BufferedReader reader = new BufferedReader(new FileReader(javaFile))) {
			String line;
			int lineNumber = 0;
			while ((line = reader.readLine()) != null) {
				lineNumber++;
				Matcher matcher = METHOD_PATTERN.matcher(line);
				if (matcher.find()) {
					String methodName = matcher.group(1);
					if (methodName.equals(targetMethodName)) {
						String className = javaFile.getName().replace(".java", "");
						JavaMethodInfo methodInfo = new JavaMethodInfo(className, methodName, lineNumber);
						return methodInfo;
					}
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return null;
	}

	public List<String> extractQueryIDs(File javaFile) {
		List<String> queryIDs = new ArrayList<>();
		try (BufferedReader reader = new BufferedReader(new FileReader(javaFile))) {
			String line;
			while ((line = reader.readLine()) != null) {
				Matcher matcher = QUERY_PATTERN.matcher(line);
				while (matcher.find()) {
					String queryID = matcher.group(1);
					if (!queryIDs.contains(queryID)) {
						queryIDs.add(queryID);
					}
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return queryIDs;
	}

	// 쿼리 ID와 라인 번호를 함께 반환
	public Map<String, Integer> extractQueryIDsWithLineNumbers(File javaFile) {
		Map<String, Integer> queryMap = new LinkedHashMap<>();
		try (BufferedReader reader = new BufferedReader(new FileReader(javaFile))) {
			String line;
			int lineNumber = 0;
			while ((line = reader.readLine()) != null) {
				lineNumber++;
				Matcher matcher = QUERY_PATTERN.matcher(line);
				while (matcher.find()) {
					String queryID = matcher.group(1);
					// 중복 쿼리 ID는 첫 번째 발견된 라인 번호만 저장
					if (!queryMap.containsKey(queryID)) {
						queryMap.put(queryID, lineNumber);
					}
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return queryMap;
	}

	// 특정 메소드 내의 쿼리 ID만 추출
	public Map<String, Integer> extractQueryIDsInMethod(File javaFile, JavaMethodInfo methodInfo) {
		Map<String, Integer> queryMap = new LinkedHashMap<>();
		Map<String, String> varToQueryMap = new LinkedHashMap<>(); // 변수명 -> 쿼리ID 매핑

		try (BufferedReader reader = new BufferedReader(new FileReader(javaFile))) {
			String line;
			int lineNumber = 0;
			int braceCount = 0;
			boolean inMethod = false;

			while ((line = reader.readLine()) != null) {
				lineNumber++;

				// 메소드 시작 라인에 도달
				if (lineNumber == methodInfo.getLineNumber()) {
					inMethod = true;
				}

				if (inMethod) {
					// 중괄호 카운팅
					for (char c : line.toCharArray()) {
						if (c == '{') braceCount++;
						if (c == '}') braceCount--;
					}

					// 1. 변수 할당 패턴 찾기 (sqlID = "쿼리ID")
					Matcher varMatcher = QUERY_VAR_PATTERN.matcher(line);
					while (varMatcher.find()) {
						String varName = varMatcher.group(1);
						String queryID = varMatcher.group(2);
						// sqlID, queryId 등 쿼리 관련 변수명만 저장
						if (varName.toLowerCase().contains("sql") ||
						    varName.toLowerCase().contains("query") ||
						    varName.toLowerCase().contains("id")) {
							varToQueryMap.put(varName, queryID);
						}
					}

					// 2. 직접 문자열로 쿼리 호출 (MDaoUtilSingle.getData("쿼리ID", ...))
					Matcher matcher = QUERY_PATTERN.matcher(line);
					while (matcher.find()) {
						String queryID = matcher.group(1);
						if (!queryMap.containsKey(queryID)) {
							queryMap.put(queryID, lineNumber);
						}
					}

					// 3. 변수를 사용한 쿼리 호출 (MDaoUtilSingle.getData(sqlID, ...))
					Matcher varCallMatcher = QUERY_VAR_CALL_PATTERN.matcher(line);
					while (varCallMatcher.find()) {
						String varName = varCallMatcher.group(1);
						// 변수 매핑에서 쿼리 ID 찾기
						if (varToQueryMap.containsKey(varName)) {
							String queryID = varToQueryMap.get(varName);
							if (!queryMap.containsKey(queryID)) {
								queryMap.put(queryID, lineNumber);
							}
						}
					}

					// 메소드 종료 (모든 중괄호가 닫힘)
					if (braceCount == 0 && lineNumber > methodInfo.getLineNumber()) {
						break;
					}
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return queryMap;
	}
}
