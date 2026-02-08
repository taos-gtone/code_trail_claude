package com.taos.codetrail.analyzer;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Stack;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.taos.codetrail.model.ButtonInfo;
import com.taos.codetrail.model.GridLinkInfo;

public class JspAnalyzer {
//
	// 버튼 패턴
	// ${btnel.getButton(..., function:"함수명", ...)}
	// <AMLTag:buttonAuth ... function="함수명" .../>
	// <AMLTag:buttonAuth ... function="함수명" ...>
	private static final Pattern BUTTON_PATTERN_1 = Pattern.compile("\\$\\{btnel\\.getButton");
	private static final Pattern BUTTON_PATTERN_2 = Pattern.compile("<AMLTag:buttonAuth");
	private static final Pattern FUNCTION_ATTR = Pattern.compile("function\\s*[:=]\\s*['\"]([^'\"]+)['\"]");
	private static final Pattern BTN_NAME_ATTR = Pattern.compile("(?:defaultValue|name)\\s*[:=]\\s*['\"]([^'\"]+)['\"]");
	private static final Pattern BTN_ID_ATTR = Pattern.compile("(?:btnID|id)\\s*[:=]\\s*['\"]([^'\"]+)['\"]");

	// 팝업 호출 패턴
	private static final Pattern POPUP_PATTERN = Pattern.compile("(?:window\\.open|popupOpen|openPopup)\\s*\\([^)]*['\"]([^'\"]*\\.jsp)['\"]");

	// 화면명 패턴 (Description 또는 Comment)
	private static final Pattern DESCRIPTION_PATTERN = Pattern.compile("(?:Description|Comment)\\s*:\\s*(.+)");

	public List<File> findAllJspFiles(String jspDir) {
		List<File> jspFiles = new ArrayList<>();
		File dir = new File(jspDir);
		if (dir.exists() && dir.isDirectory()) {
			findJspFilesRecursive(dir, jspFiles);
		}
		return jspFiles;
	}

	private void findJspFilesRecursive(File dir, List<File> jspFiles) {
		File[] files = dir.listFiles();
		if (files != null) {
			for (File file : files) {
				if (file.isDirectory()) {
					findJspFilesRecursive(file, jspFiles);
				} else if (file.getName().endsWith(".jsp")) {
					jspFiles.add(file);
				}
			}
		}
	}

	public List<ButtonInfo> parseButtons(File jspFile) {
		List<ButtonInfo> buttons = new ArrayList<>();
		try (BufferedReader reader = new BufferedReader(new FileReader(jspFile))) {
			String line;
			int lineNumber = 0;
			StringBuilder buttonBuffer = new StringBuilder();
			int buttonStartLine = 0;
			boolean inButton1 = false;
			boolean inButton2 = false;

			while ((line = reader.readLine()) != null) {
				lineNumber++;

				// 패턴 1: ${btnel.getButton 시작
				if (line.contains("${btnel.getButton")) {
					buttonStartLine = lineNumber;
					buttonBuffer = new StringBuilder();
					buttonBuffer.append(line);
					inButton1 = true;

					// 같은 라인에 끝나는 경우
					if (line.contains(")}")) {
						String buttonTag = buttonBuffer.toString();
						ButtonInfo button = extractButtonInfo(buttonTag, buttonStartLine);
						if (button != null) {
							buttons.add(button);
						}
						inButton1 = false;
					}
				} else if (inButton1) {
					buttonBuffer.append(line);
					if (line.contains(")}")) {
						String buttonTag = buttonBuffer.toString();
						ButtonInfo button = extractButtonInfo(buttonTag, buttonStartLine);
						if (button != null) {
							buttons.add(button);
						}
						inButton1 = false;
					}
				}

				// 패턴 2: <AMLTag:buttonAuth 시작
				if (line.contains("<AMLTag:buttonAuth")) {
					buttonStartLine = lineNumber;
					buttonBuffer = new StringBuilder();
					buttonBuffer.append(line);
					inButton2 = true;

					// 같은 라인에 끝나는 경우
					if (line.contains("/>") || line.contains("</AMLTag:buttonAuth>")) {
						String buttonTag = buttonBuffer.toString();
						ButtonInfo button = extractButtonInfo(buttonTag, buttonStartLine);
						if (button != null) {
							buttons.add(button);
						}
						inButton2 = false;
					}
				} else if (inButton2) {
					buttonBuffer.append(line);
					if (line.contains("/>") || line.contains("</AMLTag:buttonAuth>")) {
						String buttonTag = buttonBuffer.toString();
						ButtonInfo button = extractButtonInfo(buttonTag, buttonStartLine);
						if (button != null) {
							buttons.add(button);
						}
						inButton2 = false;
					}
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return buttons;
	}

	private ButtonInfo extractButtonInfo(String buttonTag, int lineNumber) {
		Matcher funcMatcher = FUNCTION_ATTR.matcher(buttonTag);
		if (!funcMatcher.find()) {
			return null;
		}
		String functionName = funcMatcher.group(1);

		String buttonName = "";
		Matcher nameMatcher = BTN_NAME_ATTR.matcher(buttonTag);
		if (nameMatcher.find()) {
			buttonName = nameMatcher.group(1);
		}

		String buttonId = "";
		Matcher idMatcher = BTN_ID_ATTR.matcher(buttonTag);
		if (idMatcher.find()) {
			buttonId = idMatcher.group(1);
		}

		return new ButtonInfo(buttonId, buttonName, functionName, lineNumber);
	}

	public List<String> findPopupCalls(File jspFile) {
		List<String> popupJsps = new ArrayList<>();
		try (BufferedReader reader = new BufferedReader(new FileReader(jspFile))) {
			String line;
			while ((line = reader.readLine()) != null) {
				Matcher matcher = POPUP_PATTERN.matcher(line);
				while (matcher.find()) {
					String jspName = matcher.group(1);
					// 파일명만 추출 (경로 제거)
					if (jspName.contains("/")) {
						jspName = jspName.substring(jspName.lastIndexOf("/") + 1);
					}
					if (!popupJsps.contains(jspName)) {
						popupJsps.add(jspName);
					}
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return popupJsps;
	}

	public String extractPageDescription(File jspFile) {
		try (BufferedReader reader = new BufferedReader(new FileReader(jspFile))) {
			String line;
			while ((line = reader.readLine()) != null) {
				Matcher matcher = DESCRIPTION_PATTERN.matcher(line);
				if (matcher.find()) {
					String description = matcher.group(1).trim();
					// 주석 제거
					description = description.replaceAll("\\*/.*", "").trim();
					return description;
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return "";
	}

	// DevExtreme 그리드 링크 컬럼 파싱
	// {dataField:'SSPS_TYP_NM', caption:'Rule 명칭', "cssClass": "link", ...}
	public List<GridLinkInfo> parseGridLinks(File jspFile) {
		List<GridLinkInfo> gridLinks = new ArrayList<>();
		try (BufferedReader reader = new BufferedReader(new FileReader(jspFile))) {
			String line;
			int lineNumber = 0;

			// 여러 라인에 걸친 문자열 추적
			boolean inString = false;
			char stringChar = '\0';

			// 스택 기반 객체 추적 (모든 깊이의 객체를 감지)
			java.util.Stack<ObjectTracker> objectStack = new java.util.Stack<>();

			while ((line = reader.readLine()) != null) {
				lineNumber++;

				// 중괄호 추적 (문자열 내부 제외)
				for (int i = 0; i < line.length(); i++) {
					char c = line.charAt(i);
					char prevChar = (i > 0) ? line.charAt(i - 1) : '\0';

					// 문자열 시작/종료 추적 (이스케이프 처리)
					if ((c == '"' || c == '\'') && prevChar != '\\') {
						if (!inString) {
							inString = true;
							stringChar = c;
						} else if (c == stringChar) {
							inString = false;
							stringChar = '\0';
						}
					}

					// 문자열 내부가 아닐 때만 중괄호 추적
					if (!inString) {
						if (c == '{') {
							// 새 객체 시작 (모든 깊이에서)
							ObjectTracker tracker = new ObjectTracker();
							tracker.startLineNumber = lineNumber;
							tracker.lineBuffer = new StringBuilder();
							tracker.lines = new ArrayList<>();
							tracker.lineNumbers = new ArrayList<>();
							objectStack.push(tracker);
							System.out.println("[GridLink Debug] 객체 시작 (라인 " + lineNumber + ", 깊이=" + objectStack.size() + ")");
						} else if (c == '}') {
							// 객체 종료 (모든 깊이에서)
							if (!objectStack.isEmpty()) {
								ObjectTracker tracker = objectStack.pop();
								// 현재 라인도 추가
								if (!tracker.lines.contains(line)) {
									tracker.lines.add(line);
									tracker.lineNumbers.add(lineNumber);
								}
								tracker.lineBuffer.append(line);
								String objectContent = tracker.lineBuffer.toString();

								System.out.println("[GridLink Debug] 객체 종료 (라인 " + tracker.startLineNumber + "-" + lineNumber + ", 깊이=" + (objectStack.size() + 1) + ")");

								// dataField가 있는 객체만 처리
								if (objectContent.contains("dataField")) {
									System.out.println("[GridLink Debug] dataField 객체 발견 (라인 " + tracker.startLineNumber + "-" + lineNumber + ")");

									// cssClass 체크 (정규식으로 정확하게 체크)
									Pattern cssLinkPattern = Pattern.compile("cssClass\\s*:\\s*['\"]link['\"]");
									Matcher cssLinkMatcher = cssLinkPattern.matcher(objectContent);

									if (cssLinkMatcher.find()) {
										String dataField = extractAttribute(objectContent, "dataField");
										String caption = extractAttribute(objectContent, "caption");

										System.out.println("[GridLink Debug]   - cssClass:link 포함");
										System.out.println("[GridLink Debug]   - dataField: " + dataField);
										System.out.println("[GridLink Debug]   - caption: " + caption);

										if (dataField != null && !dataField.isEmpty()) {
											// 중복 체크: 이미 같은 dataField가 있으면 추가하지 않음
											boolean isDuplicate = false;
											for (GridLinkInfo existing : gridLinks) {
												if (existing.getDataField().equals(dataField)) {
													isDuplicate = true;
													System.out.println("[GridLink Debug]   -> 중복 dataField (건너뜀): " + dataField);
													break;
												}
											}

											if (!isDuplicate) {
												// dataField가 있는 라인 번호 찾기
												int dataFieldLine = findLineWithAttribute(tracker.lines, tracker.lineNumbers, "dataField");
												gridLinks.add(new GridLinkInfo(dataField, caption != null ? caption : "", dataFieldLine));
												System.out.println("[GridLink Debug]   -> GridLinkInfo 추가됨!");
											}
										} else {
											System.out.println("[GridLink Debug]   -> dataField가 null 또는 empty (건너뜀)");
										}
									} else {
										System.out.println("[GridLink Debug]   - cssClass:link 없음 (건너뜀)");
									}
								}
							}
						}
					}
				}

				// 모든 활성 객체에 현재 라인 추가
				for (ObjectTracker tracker : objectStack) {
					tracker.lines.add(line);
					tracker.lineNumbers.add(lineNumber);
					tracker.lineBuffer.append(line).append(" ");
				}
			}

			System.out.println("[GridLink Debug] " + jspFile.getName() + " 파싱 완료: 총 " + gridLinks.size() + "개 발견");

		} catch (IOException e) {
			e.printStackTrace();
		}
		return gridLinks;
	}

	// 객체 추적을 위한 내부 클래스
	private static class ObjectTracker {
		int startLineNumber;
		StringBuilder lineBuffer;
		List<String> lines;
		List<Integer> lineNumbers;
	}

	// 특정 속성이 있는 라인 번호 찾기
	private int findLineWithAttribute(List<String> lines, List<Integer> lineNumbers, String attrName) {
		Pattern pattern = Pattern.compile(attrName + "\\s*:");
		for (int i = 0; i < lines.size(); i++) {
			Matcher matcher = pattern.matcher(lines.get(i));
			if (matcher.find()) {
				return lineNumbers.get(i);
			}
		}
		// 못 찾으면 첫 라인 반환
		return lineNumbers.isEmpty() ? 0 : lineNumbers.get(0);
	}

	// 속성 값 추출 (dataField, caption 등)
	private String extractAttribute(String content, String attrName) {
		// 1. msgel.getMsg 패턴 체크: caption:'${msgel.getMsg("코드","실제텍스트")}'
		// 두 번째 파라미터인 "실제텍스트"를 추출
		Pattern msgPattern = Pattern.compile(attrName + "\\s*:\\s*['\"]\\$\\{msgel\\.getMsg\\([^,]+,\\s*['\"]([^'\"]+)['\"]");
		Matcher msgMatcher = msgPattern.matcher(content);
		if (msgMatcher.find()) {
			return msgMatcher.group(1);
		}

		// 2. 일반 문자열 패턴: attrName:'value' 또는 attrName: "value"
		Pattern pattern = Pattern.compile(attrName + "\\s*:\\s*['\"]([^'\"]+)['\"]");
		Matcher matcher = pattern.matcher(content);
		if (matcher.find()) {
			return matcher.group(1);
		}
		return null;
	}
}
