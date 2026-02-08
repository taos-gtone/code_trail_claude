package com.taos.codetrail.analyzer;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.taos.codetrail.model.FunctionInfo;

public class JavaScriptAnalyzer {

	// JavaScript 함수 정의 패턴
	// function 함수명() { ... }
	// var 함수명 = function() { ... }
	// 함수명 = function() { ... }
	private static final Pattern FUNCTION_PATTERN = Pattern.compile(
		"(?:function\\s+(\\w+)|(?:var\\s+)?(\\w+)\\s*=\\s*function)\\s*\\("
	);

	// classID 패턴
	// var classID = "클래스명";
	// classID = "클래스명";
	private static final Pattern CLASS_ID_PATTERN = Pattern.compile(
		"(?:var\\s+)?classID\\s*=\\s*['\"]([^'\"]+)['\"]"
	);

	// methodID 패턴
	// var methodID = "메소드명";
	// methodID = "메소드명";
	private static final Pattern METHOD_ID_PATTERN = Pattern.compile(
		"(?:var\\s+)?methodID\\s*=\\s*['\"]([^'\"]+)['\"]"
	);

	// pageID 패턴 (팝업 JSP 호출용)
	// form2.pageID.value = "AML_20_01_10_08";
	// pageID.value = "AML_20_01_10_08";
	private static final Pattern PAGE_ID_PATTERN = Pattern.compile(
		"pageID\\.value\\s*=\\s*['\"]([^'\"]+)['\"]"
	);

	public FunctionInfo findFunction(File jspFile, String functionName) {
		try (BufferedReader reader = new BufferedReader(new FileReader(jspFile))) {
			String line;
			int lineNumber = 0;
			boolean inFunction = false;
			int functionStartLine = 0;
			StringBuilder functionContent = new StringBuilder();

			while ((line = reader.readLine()) != null) {
				lineNumber++;

				// 함수 시작 찾기
				if (!inFunction) {
					Matcher matcher = FUNCTION_PATTERN.matcher(line);
					while (matcher.find()) {
						String foundFuncName = matcher.group(1);
						if (foundFuncName == null) {
							foundFuncName = matcher.group(2);
						}
						if (foundFuncName != null && foundFuncName.equals(functionName)) {
							inFunction = true;
							functionStartLine = lineNumber;
							functionContent.append(line).append("\n");
							break;
						}
					}
				} else {
					functionContent.append(line).append("\n");

					// 함수 종료 감지 (간단한 방법: 닫는 중괄호)
					// 더 정교한 방법은 중괄호 카운팅이 필요
					if (line.trim().startsWith("}") && countBraces(functionContent.toString())) {
						// 함수 내용에서 classID, methodID, pageID 추출
						String classID = extractClassID(functionContent.toString());
						String methodID = extractMethodID(functionContent.toString());
						String pageID = extractPageID(functionContent.toString());

						// classID가 함수 내에 없으면 JSP 파일 전체에서 찾기
						// 단, popupPageID만 있는 경우(Java 호출이 없는 팝업 전용 함수)는 제외
					if (classID == null && pageID == null) {
							classID = findClassIDInJsp(jspFile);
						}

						FunctionInfo funcInfo = new FunctionInfo(functionName, functionStartLine);
						funcInfo.setClassID(classID);
						funcInfo.setMethodName(methodID);
						funcInfo.setPopupPageID(pageID);
						return funcInfo;
					}
				}
			}

			// 함수를 찾았지만 끝나지 않은 경우
			if (inFunction) {
				String classID = extractClassID(functionContent.toString());
				String methodID = extractMethodID(functionContent.toString());
				String pageID = extractPageID(functionContent.toString());

				// classID가 함수 내에 없으면 JSP 파일 전체에서 찾기
				// 단, popupPageID만 있는 경우(Java 호출이 없는 팝업 전용 함수)는 제외
				if (classID == null && pageID == null) {
					classID = findClassIDInJsp(jspFile);
				}

				FunctionInfo funcInfo = new FunctionInfo(functionName, functionStartLine);
				funcInfo.setClassID(classID);
				funcInfo.setMethodName(methodID);
				funcInfo.setPopupPageID(pageID);
				return funcInfo;
			}

		} catch (IOException e) {
			e.printStackTrace();
		}
		return null;
	}

	private boolean countBraces(String content) {
		int openCount = 0;
		int closeCount = 0;
		for (char c : content.toCharArray()) {
			if (c == '{') openCount++;
			if (c == '}') closeCount++;
		}
		return openCount > 0 && openCount == closeCount;
	}

	private String extractClassID(String functionContent) {
		Matcher matcher = CLASS_ID_PATTERN.matcher(functionContent);
		if (matcher.find()) {
			return matcher.group(1);
		}
		return null;
	}

	private String extractMethodID(String functionContent) {
		Matcher matcher = METHOD_ID_PATTERN.matcher(functionContent);
		if (matcher.find()) {
			return matcher.group(1);
		}
		return null;
	}

	private String extractPageID(String functionContent) {
		Matcher matcher = PAGE_ID_PATTERN.matcher(functionContent);
		if (matcher.find()) {
			return matcher.group(1);
		}
		return null;
	}

	// JSP 파일 전체에서 classID 찾기
	private String findClassIDInJsp(File jspFile) {
		try (BufferedReader reader = new BufferedReader(new FileReader(jspFile))) {
			String line;
			while ((line = reader.readLine()) != null) {
				Matcher matcher = CLASS_ID_PATTERN.matcher(line);
				if (matcher.find()) {
					return matcher.group(1);
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return null;
	}

	// DevExtreme 그리드 셀 클릭 핸들러 찾기
	// function clickCellGrid... 함수에서 if(columnId == "dataField") 부분 찾기
	public Integer findClickCellHandler(File jspFile, String dataField) {
		try (BufferedReader reader = new BufferedReader(new FileReader(jspFile))) {
			String line;
			int lineNumber = 0;
			boolean inClickCellFunction = false;
			int braceCount = 0;

			// columnId 체크 패턴: if(columnId == "SSPS_TYP_NM") 또는 if (columnId == 'SSPS_TYP_NM')
			Pattern columnIdPattern = Pattern.compile("if\\s*\\(\\s*columnId\\s*==\\s*['\"]" + Pattern.quote(dataField) + "['\"]\\s*\\)");

			while ((line = reader.readLine()) != null) {
				lineNumber++;

				// clickCellGrid 함수 시작 찾기
				if (!inClickCellFunction && line.contains("function") && line.contains("clickCellGrid")) {
					inClickCellFunction = true;
					braceCount = 0;
				}

				if (inClickCellFunction) {
					// 중괄호 카운팅
					for (char c : line.toCharArray()) {
						if (c == '{') braceCount++;
						if (c == '}') braceCount--;
					}

					// columnId 체크하는 부분 찾기
					Matcher matcher = columnIdPattern.matcher(line);
					if (matcher.find()) {
						return lineNumber;
					}

					// 함수 종료
					if (braceCount == 0 && lineNumber > 0) {
						inClickCellFunction = false;
					}
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return null;
	}

	// columnId 체크 블록 내에서 팝업 pageID 찾기
	// if(columnId == "dataField") { ... form2.pageID.value = "AML_20_01_10_03"; ... }
	public List<String> findPopupCallsInColumnIdBlock(File jspFile, String dataField, int columnIdLine) {
		List<String> popupPageIDs = new ArrayList<>();
		try (BufferedReader reader = new BufferedReader(new FileReader(jspFile))) {
			String line;
			int lineNumber = 0;
			boolean inColumnIdBlock = false;
			int braceCount = 0;

			while ((line = reader.readLine()) != null) {
				lineNumber++;

				// columnId 체크 라인에 도달
				if (lineNumber == columnIdLine) {
					inColumnIdBlock = true;
					braceCount = 0;
				}

				if (inColumnIdBlock) {
					// 중괄호 카운팅
					for (char c : line.toCharArray()) {
						if (c == '{') braceCount++;
						if (c == '}') braceCount--;
					}

					// pageID.value = "값" 패턴 찾기
					Matcher matcher = PAGE_ID_PATTERN.matcher(line);
					if (matcher.find()) {
						String pageID = matcher.group(1);
						if (!popupPageIDs.contains(pageID)) {
							popupPageIDs.add(pageID);
						}
					}

					// if 블록 종료 (중괄호가 모두 닫힘)
					if (braceCount < 0) {
						break;
					}
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return popupPageIDs;
	}
}
