package com.taos.codetrail.views;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.core.filesystem.EFS;
import org.eclipse.core.filesystem.IFileStore;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jface.viewers.DoubleClickEvent;
import org.eclipse.jface.viewers.IDoubleClickListener;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.graphics.Image;
import org.eclipse.ui.ISharedImages;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.DirectoryDialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.ProgressBar;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;
import org.eclipse.ui.part.ViewPart;
import org.eclipse.ui.texteditor.ITextEditor;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.ui.IEditorDescriptor;
import org.eclipse.ui.IEditorRegistry;
import org.eclipse.ui.part.FileEditorInput;
import org.eclipse.ui.ide.FileStoreEditorInput;
import org.eclipse.ui.IMemento;
import org.eclipse.ui.IViewSite;

import com.taos.codetrail.Activator;
import com.taos.codetrail.analyzer.IbatisAnalyzer;
import com.taos.codetrail.analyzer.JavaAnalyzer;
import com.taos.codetrail.analyzer.JavaScriptAnalyzer;
import com.taos.codetrail.analyzer.JspAnalyzer;
import com.taos.codetrail.model.ButtonInfo;
import com.taos.codetrail.model.FunctionInfo;
import com.taos.codetrail.model.GridLinkInfo;
import com.taos.codetrail.model.JavaMethodInfo;
import com.taos.codetrail.model.QueryInfo;
import com.taos.codetrail.model.TrailNode;
import com.taos.codetrail.model.TrailNode.NodeType;
import com.taos.codetrail.ui.TrailTreeContentProvider;

public class CodeTrailView extends ViewPart {
//
	private static final String PREF_JSP_DIR = "codetrail.jspDir";
	private static final String PREF_JAVA_DIR = "codetrail.javaDir";
	private static final String PREF_IBATIS_DIR = "codetrail.ibatisDir";
	private static final String PREF_AUTO_ANALYZE = "codetrail.autoAnalyze";
	private static final String PREF_FILTER = "codetrail.filter";

	private Text jspDirText;
	private Text javaDirText;
	private Text ibatisDirText;
	private Text filterText;
	private TreeViewer treeViewer;
	private ProgressBar progressBar;
	private Label progressLabel;
	private Button stopButton;

	private JspAnalyzer jspAnalyzer;
	private JavaScriptAnalyzer jsAnalyzer;
	private JavaAnalyzer javaAnalyzer;
	private IbatisAnalyzer ibatisAnalyzer;

	private TrailNode[] lastAnalysisResult;
	private IMemento memento;
	private Job currentAnalysisJob;

	@Override
	public void init(IViewSite site, IMemento memento) throws org.eclipse.ui.PartInitException {
		super.init(site, memento);
		this.memento = memento;
	}

	@Override
	public void createPartControl(Composite parent) {
		// 메인 컨테이너 (수직 레이아웃)
		Composite container = new Composite(parent, SWT.NONE);
		GridLayout containerLayout = new GridLayout(1, false);
		containerLayout.marginHeight = 3;
		containerLayout.marginWidth = 3;
		containerLayout.verticalSpacing = 2;
		containerLayout.horizontalSpacing = 0;
		container.setLayout(containerLayout);

		// 경로 선택 영역 (3칸 레이아웃)
		Composite pathComposite = new Composite(container, SWT.NONE);
		GridLayout pathLayout = new GridLayout(3, false);
		pathLayout.marginHeight = 0;
		pathLayout.marginWidth = 0;
		pathLayout.verticalSpacing = 2;
		pathLayout.horizontalSpacing = 3;
		pathComposite.setLayout(pathLayout);
		pathComposite.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		// JSP 폴더 선택
		Label jspLabel = new Label(pathComposite, SWT.NONE);
		jspLabel.setText("화면 JSP:");
		GridData jspLabelData = new GridData(SWT.LEFT, SWT.CENTER, false, false);
		jspLabelData.widthHint = 70;
		jspLabel.setLayoutData(jspLabelData);
		jspDirText = new Text(pathComposite, SWT.BORDER | SWT.READ_ONLY);
		jspDirText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		Button jspBrowseBtn = new Button(pathComposite, SWT.PUSH);
		jspBrowseBtn.setText("선택");
		jspBrowseBtn.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));
		jspBrowseBtn.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				selectDirectory(jspDirText, "화면 JSP 폴더 선택");
			}
		});

		// Java 폴더 선택
		Label javaLabel = new Label(pathComposite, SWT.NONE);
		javaLabel.setText("서버 Java:");
		GridData javaLabelData = new GridData(SWT.LEFT, SWT.CENTER, false, false);
		javaLabelData.widthHint = 70;
		javaLabel.setLayoutData(javaLabelData);
		javaDirText = new Text(pathComposite, SWT.BORDER | SWT.READ_ONLY);
		javaDirText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		Button javaBrowseBtn = new Button(pathComposite, SWT.PUSH);
		javaBrowseBtn.setText("선택");
		javaBrowseBtn.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));
		javaBrowseBtn.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				selectDirectory(javaDirText, "서버 Java 폴더 선택");
			}
		});

		// iBatis XML 폴더 선택
		Label ibatisLabel = new Label(pathComposite, SWT.NONE);
		ibatisLabel.setText("쿼리 XML:");
		GridData ibatisLabelData = new GridData(SWT.LEFT, SWT.CENTER, false, false);
		ibatisLabelData.widthHint = 70;
		ibatisLabel.setLayoutData(ibatisLabelData);
		ibatisDirText = new Text(pathComposite, SWT.BORDER | SWT.READ_ONLY);
		ibatisDirText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		Button ibatisBrowseBtn = new Button(pathComposite, SWT.PUSH);
		ibatisBrowseBtn.setText("선택");
		ibatisBrowseBtn.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));
		ibatisBrowseBtn.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				selectDirectory(ibatisDirText, "쿼리 XML 폴더 선택");
			}
		});

		// 컨트롤 영역 (프로그레스바 + 버튼)
		Composite controlComposite = new Composite(container, SWT.NONE);
		GridLayout controlLayout = new GridLayout(4, false);
		controlLayout.marginHeight = 0;
		controlLayout.marginWidth = 0;
		controlLayout.verticalSpacing = 2;
		controlLayout.horizontalSpacing = 3;
		controlComposite.setLayout(controlLayout);
		controlComposite.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		// ProgressBar
		progressBar = new ProgressBar(controlComposite, SWT.SMOOTH);
		GridData progressBarData = new GridData(SWT.FILL, SWT.CENTER, true, false);
		progressBarData.minimumWidth = 400;
		progressBar.setLayoutData(progressBarData);
		progressBar.setMaximum(100);
		progressBar.setSelection(0);

		// 전체분석 버튼
		Button analyzeBtn = new Button(controlComposite, SWT.PUSH);
		analyzeBtn.setText("전체분석");
		GridData analyzeData = new GridData(SWT.LEFT, SWT.CENTER, false, false);
		analyzeData.widthHint = 80;
		analyzeBtn.setLayoutData(analyzeData);
		analyzeBtn.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				analyzeCodeTrail();
			}
		});

		// 분석중지 버튼
		stopButton = new Button(controlComposite, SWT.PUSH);
		stopButton.setText("분석중지");
		GridData stopData = new GridData(SWT.LEFT, SWT.CENTER, false, false);
		stopData.widthHint = 80;
		stopButton.setLayoutData(stopData);
		stopButton.setEnabled(false);
		stopButton.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				stopAnalysis();
			}
		});

		// 진행 상태 Label (버튼 오른쪽)
		progressLabel = new Label(controlComposite, SWT.NONE);
		GridData progressData = new GridData(SWT.LEFT, SWT.CENTER, true, false);
		progressData.minimumWidth = 250;
		progressLabel.setLayoutData(progressData);
		progressLabel.setText("");

		// 화면 필터 영역
		Composite filterComposite = new Composite(container, SWT.NONE);
		GridLayout filterLayout = new GridLayout(3, false);
		filterLayout.marginHeight = 0;
		filterLayout.marginWidth = 0;
		filterLayout.verticalSpacing = 2;
		filterLayout.horizontalSpacing = 3;
		filterComposite.setLayout(filterLayout);
		filterComposite.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		// 화면 필터 라벨
		Label filterLabel = new Label(filterComposite, SWT.NONE);
		filterLabel.setText("화면 필터:");
		GridData filterLabelData = new GridData(SWT.LEFT, SWT.CENTER, false, false);
		filterLabelData.widthHint = 70;
		filterLabel.setLayoutData(filterLabelData);

		// 화면 필터 입력 필드
		filterText = new Text(filterComposite, SWT.BORDER);
		GridData filterTextData = new GridData(SWT.FILL, SWT.CENTER, true, false);
		filterTextData.horizontalSpan = 2;
		filterText.setLayoutData(filterTextData);
		filterText.addModifyListener(new ModifyListener() {
			@Override
			public void modifyText(ModifyEvent e) {
				applyFilter();
			}
		});

		// 트리 뷰어
		treeViewer = new TreeViewer(container, SWT.BORDER | SWT.H_SCROLL | SWT.V_SCROLL);
		treeViewer.getTree().setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		treeViewer.setContentProvider(new TrailTreeContentProvider());
		treeViewer.setLabelProvider(new LabelProvider() {
			@Override
			public String getText(Object element) {
				if (element instanceof TrailNode) {
					TrailNode node = (TrailNode) element;
					// 모든 노드에 대해 레이블 반환 (클릭 가능한 영역 확보)
					return node.getLabel();
				}
				return super.getText(element);
			}

			@Override
			public Image getImage(Object element) {
				// 모든 노드에서 아이콘 제거 (텍스트 프리픽스 사용)
				return null;
			}
		});

		// Alternating row colors
		treeViewer.getTree().addListener(SWT.EraseItem, new Listener() {
			@Override
			public void handleEvent(Event event) {
				// 트리 아이템의 인덱스 계산 (표시 순서 기준)
				int index = getVisibleItemIndex(event.item);

				if (index % 2 == 0) {
					// 짝수 행 - 밝은 회색
					event.gc.setBackground(new Color(event.display, 245, 245, 245));
				} else {
					// 홀수 행 - 흰색
					event.gc.setBackground(event.display.getSystemColor(SWT.COLOR_WHITE));
				}

				event.gc.fillRectangle(event.x, event.y, event.width, event.height);
				event.detail &= ~SWT.HOT;

				// JSP/POPUP 노드는 기본 텍스트 렌더링 건너뛰기 (커스텀 페인팅 사용)
				org.eclipse.swt.widgets.TreeItem item = (org.eclipse.swt.widgets.TreeItem) event.item;
				Object data = item.getData();
				if (data instanceof TrailNode) {
					TrailNode node = (TrailNode) data;
					if (node.getType() == NodeType.JSP || node.getType() == NodeType.POPUP) {
						event.detail &= ~SWT.FOREGROUND;
					}
				}
			}

			private int getVisibleItemIndex(Object item) {
				// TreeItem의 표시 순서 인덱스 계산
				int index = 0;
				org.eclipse.swt.widgets.TreeItem treeItem = (org.eclipse.swt.widgets.TreeItem) item;
				org.eclipse.swt.widgets.TreeItem parent = treeItem.getParentItem();

				if (parent == null) {
					// 최상위 아이템
					org.eclipse.swt.widgets.TreeItem[] items = treeViewer.getTree().getItems();
					for (int i = 0; i < items.length; i++) {
						if (items[i] == treeItem) {
							return i;
						}
					}
				} else {
					// 자식 아이템 - 부모의 인덱스 기준으로 계산
					int parentIndex = getVisibleItemIndex(parent);
					org.eclipse.swt.widgets.TreeItem[] siblings = parent.getItems();
					for (int i = 0; i < siblings.length; i++) {
						if (siblings[i] == treeItem) {
							return parentIndex + i + 1;
						}
					}
				}
				return index;
			}
		});

		// JSP/POPUP 노드에 대한 커스텀 페인팅 (텍스트만 렌더링)
		treeViewer.getTree().addListener(SWT.PaintItem, new Listener() {
			@Override
			public void handleEvent(Event event) {
				org.eclipse.swt.widgets.TreeItem item = (org.eclipse.swt.widgets.TreeItem) event.item;
				Object data = item.getData();

				if (data instanceof TrailNode) {
					TrailNode node = (TrailNode) data;

					// JSP 또는 POPUP 노드인 경우에만 커스텀 페인팅
					if (node.getType() == NodeType.JSP || node.getType() == NodeType.POPUP) {
						String label = node.getLabel();
						int x = event.x;
						int y = event.y + (event.height - event.gc.getFontMetrics().getHeight()) / 2;

						// 텍스트 그리기 (아이콘 없이)
						event.gc.drawText(label, x, y, true);
					}
				}
			}
		});

		// 더블클릭 이벤트 - 파일 열기
		treeViewer.addDoubleClickListener(new IDoubleClickListener() {
			@Override
			public void doubleClick(DoubleClickEvent event) {
				IStructuredSelection selection = (IStructuredSelection) event.getSelection();
				if (selection.getFirstElement() instanceof TrailNode) {
					TrailNode node = (TrailNode) selection.getFirstElement();

					// 디버깅: 노드 정보 출력
					System.out.println("더블클릭된 노드:");
					System.out.println("  Type: " + node.getType());
					System.out.println("  Label: " + node.getLabel());
					System.out.println("  FilePath: " + node.getFilePath());
					System.out.println("  LineNumber: " + node.getLineNumber());

					// JSP/POPUP 노드는 파일만 열고, XML 및 다른 노드는 라인 번호로 이동
					int lineNumber;
					if (node.getType() == NodeType.JSP || node.getType() == NodeType.POPUP) {
						// JSP/POPUP은 파일 열고 첫 번째 라인으로 이동
						lineNumber = 1;
					} else if (node.getType() == NodeType.XML) {
						// XML은 해당 쿼리 라인으로 이동
						lineNumber = node.getLineNumber();
					} else {
						// 나머지(BUTTON, FUNCTION, JAVA_METHOD, QUERY)는 해당 라인으로 이동
						lineNumber = node.getLineNumber();
					}

					System.out.println("  최종 LineNumber: " + lineNumber);
					System.out.println("  openFileAtLine 호출 중...");

					openFileAtLine(node.getFilePath(), lineNumber);
				}
			}
		});

		// Analyzer 초기화
		jspAnalyzer = new JspAnalyzer();
		jsAnalyzer = new JavaScriptAnalyzer();
		javaAnalyzer = new JavaAnalyzer();
		ibatisAnalyzer = new IbatisAnalyzer();

		// 저장된 폴더 경로 로드
		loadPreferences();
	}

	private void selectDirectory(Text textField, String title) {
		DirectoryDialog dialog = new DirectoryDialog(getSite().getShell());
		dialog.setText(title);
		String selectedDir = dialog.open();
		if (selectedDir != null) {
			textField.setText(selectedDir);
		}
	}

	private void analyzeCodeTrail() {
		final String jspDir = jspDirText.getText().trim();
		final String javaDir = javaDirText.getText().trim();
		final String ibatisDir = ibatisDirText.getText().trim();

		if (jspDir.isEmpty() || javaDir.isEmpty() || ibatisDir.isEmpty()) {
			return;
		}

		// UI 초기화
		Display.getDefault().asyncExec(new Runnable() {
			@Override
			public void run() {
				progressBar.setSelection(0);
				progressLabel.setText("0% - 00:00");
				stopButton.setEnabled(true);
			}
		});

		currentAnalysisJob = new Job("Code Trail 분석 중...") {
			@Override
			protected IStatus run(IProgressMonitor monitor) {
				final long startTime = System.currentTimeMillis();

				try {
					// 모든 JSP 파일 검색
					List<File> jspFiles = jspAnalyzer.findAllJspFiles(jspDir);
					final int totalFiles = jspFiles.size();

					monitor.beginTask("코드 흐름 분석 중...", totalFiles);

					List<TrailNode> rootNodes = new ArrayList<>();
					Set<String> visitedJsps = new HashSet<>();

					int pageNumber = 1;
					int analyzedCount = 0;

					for (int i = 0; i < jspFiles.size(); i++) {
						// 취소 확인
						if (monitor.isCanceled()) {
							final int canceledCount = analyzedCount;
							Display.getDefault().asyncExec(new Runnable() {
								@Override
								public void run() {
									progressBar.setSelection(0);
									progressLabel.setText("분석 취소됨");
									stopButton.setEnabled(false);
									MessageDialog.openInformation(
										getSite().getShell(),
										"분석 취소",
										"분석이 취소되었습니다.\n분석된 화면: " + canceledCount + "개"
									);
								}
							});
							return Status.CANCEL_STATUS;
						}

						File jspFile = jspFiles.get(i);
						TrailNode jspNode = analyzeJspFile(jspFile, jspDir, javaDir, ibatisDir, visitedJsps, pageNumber);
						if (jspNode != null) {
							rootNodes.add(jspNode);
							pageNumber++;
							analyzedCount++;
						}

						// 진행률 업데이트 (모든 파일마다)
						final int currentIndex = i + 1;
						final int progress = (int) ((currentIndex * 100.0) / totalFiles);
						final long elapsedTime = System.currentTimeMillis() - startTime;
						final int minutes = (int) (elapsedTime / 60000);
						final int seconds = (int) ((elapsedTime % 60000) / 1000);
						final String timeStr = String.format("%02d:%02d", minutes, seconds);
						final int currentAnalyzedCount = analyzedCount;

						Display.getDefault().syncExec(new Runnable() {
							@Override
							public void run() {
								if (!progressBar.isDisposed()) {
									progressBar.setSelection(progress);
									progressLabel.setText("분석진행율 - " + currentAnalyzedCount + "/" + totalFiles + ", " + progress + "% [" + timeStr + "]");
								}
							}
						});

						monitor.worked(1);
					}

					// UI 업데이트
					final TrailNode[] resultNodes = rootNodes.toArray(new TrailNode[0]);
					final long totalTime = System.currentTimeMillis() - startTime;
					final int totalMinutes = (int) (totalTime / 60000);
					final int totalSeconds = (int) ((totalTime % 60000) / 1000);
					final String totalTimeStr = String.format("%02d:%02d", totalMinutes, totalSeconds);
					final int finalAnalyzedCount = analyzedCount;

					Display.getDefault().syncExec(new Runnable() {
						@Override
						public void run() {
							// 분석 결과 저장
							lastAnalysisResult = resultNodes;
							savePreferences();
							// 필터 적용하여 트리에 표시
							applyFilter();

							progressBar.setSelection(100);
							progressLabel.setText("분석진행율 - " + finalAnalyzedCount + "/" + totalFiles + ", 100% [" + totalTimeStr + "] (완료)");
							stopButton.setEnabled(false);

							// 분석 완료 메시지
							MessageDialog.openInformation(
								getSite().getShell(),
								"분석 완료",
								"코드 흐름 분석이 완료되었습니다.\n\n" +
								"분석된 화면: " + finalAnalyzedCount + "개\n" +
								"소요 시간: " + totalTimeStr
							);
						}
					});

					monitor.done();
					return Status.OK_STATUS;
				} catch (Exception e) {
					Display.getDefault().syncExec(new Runnable() {
						@Override
						public void run() {
							progressBar.setSelection(0);
							progressLabel.setText("분석 중 오류 발생");
							stopButton.setEnabled(false);
							MessageDialog.openError(
								getSite().getShell(),
								"분석 오류",
								"분석 중 오류가 발생했습니다:\n" + e.getMessage()
							);
						}
					});
					return new Status(Status.ERROR, "code_trail_claude", "분석 중 오류 발생", e);
				}
			}
		};
		currentAnalysisJob.setUser(true);
		currentAnalysisJob.schedule();
	}

	private void stopAnalysis() {
		if (currentAnalysisJob != null) {
			currentAnalysisJob.cancel();
			stopButton.setEnabled(false);
		}
	}

	private void applyFilter() {
		String filter = filterText.getText().trim();

		// 분석 결과가 없으면 아무것도 하지 않음
		if (lastAnalysisResult == null || lastAnalysisResult.length == 0) {
			return;
		}

		// 필터가 비어있으면 전체 결과 표시
		if (filter.isEmpty()) {
			Display.getDefault().asyncExec(new Runnable() {
				@Override
				public void run() {
					treeViewer.setInput(lastAnalysisResult);
					treeViewer.expandToLevel(1);
				}
			});
			return;
		}

		// 필터 적용: JSP 파일명이 필터 텍스트로 시작하는 노드만 선택
		List<TrailNode> filteredNodes = new ArrayList<>();
		for (TrailNode node : lastAnalysisResult) {
			// JSP 노드의 파일명 추출
			String filePath = node.getFilePath();
			if (filePath != null && !filePath.isEmpty()) {
				File file = new File(filePath);
				String fileName = file.getName();
				if (fileName.startsWith(filter)) {
					filteredNodes.add(node);
				}
			}
		}

		final TrailNode[] filteredArray = filteredNodes.toArray(new TrailNode[0]);
		Display.getDefault().asyncExec(new Runnable() {
			@Override
			public void run() {
				treeViewer.setInput(filteredArray);
				treeViewer.expandToLevel(1);
			}
		});
	}

	private TrailNode analyzeJspFile(File jspFile, String jspDir, String javaDir, String ibatisDir, Set<String> visitedJsps, int pageNumber) {
		// 순환 참조 방지
		if (visitedJsps.contains(jspFile.getAbsolutePath())) {
			return null;
		}
		visitedJsps.add(jspFile.getAbsolutePath());

		// 화면명 추출
		String pageDescription = jspAnalyzer.extractPageDescription(jspFile);
		String jspLabel;
		if (pageNumber > 0) {
			jspLabel = "[JSP] " + pageNumber + ". " + jspFile.getName();
		} else {
			jspLabel = "[JSP] " + jspFile.getName();
		}
		if (!pageDescription.isEmpty()) {
			jspLabel += " - " + pageDescription;
		}

		TrailNode jspNode = new TrailNode(jspLabel, jspFile.getAbsolutePath(), 1, NodeType.JSP);

		// 버튼 파싱
		List<ButtonInfo> buttons = jspAnalyzer.parseButtons(jspFile);
		for (ButtonInfo button : buttons) {
			String buttonLabel = "[Button] " + button.getButtonName() + " - " + button.getFunctionName() + " (" + button.getLineNumber() + ")";
			TrailNode buttonNode = new TrailNode(buttonLabel, jspFile.getAbsolutePath(), button.getLineNumber(), NodeType.BUTTON);
			jspNode.addChild(buttonNode);

			// JavaScript 함수 분석
			FunctionInfo funcInfo = jsAnalyzer.findFunction(jspFile, button.getFunctionName());
			if (funcInfo != null) {
				String funcLabel = "[JS] " + funcInfo.getFunctionName();
				if (funcInfo.getClassID() != null) {
					funcLabel += " → 호출: " + funcInfo.getClassID();
					if (funcInfo.getMethodName() != null) {
						funcLabel += "." + funcInfo.getMethodName();
					}
				}
				funcLabel += " (" + funcInfo.getLineNumber() + ")";
				TrailNode funcNode = new TrailNode(funcLabel, jspFile.getAbsolutePath(), funcInfo.getLineNumber(), NodeType.FUNCTION);
				buttonNode.addChild(funcNode);

				// Java 클래스 분석
				if (funcInfo.getClassID() != null) {
					File javaFile = javaAnalyzer.findJavaFile(javaDir, funcInfo.getClassID());
					if (javaFile != null) {
						// methodID가 있으면 특정 메소드 찾기, 없으면 첫 번째 메소드 찾기
						JavaMethodInfo methodInfo = javaAnalyzer.findMethod(javaFile, funcInfo.getMethodName());
						if (methodInfo != null) {
							String methodLabel = "[Java] " + javaFile.getName() + "." + methodInfo.getMethodName() + " (" + methodInfo.getLineNumber() + ")";
							TrailNode methodNode = new TrailNode(methodLabel, javaFile.getAbsolutePath(), methodInfo.getLineNumber(), NodeType.JAVA_METHOD);
							funcNode.addChild(methodNode);

							// iBatis 쿼리 분석 (해당 메소드 내부만)
							Map<String, Integer> queryMap = javaAnalyzer.extractQueryIDsInMethod(javaFile, methodInfo);
							for (Map.Entry<String, Integer> entry : queryMap.entrySet()) {
								String queryID = entry.getKey();
								int queryLineNumber = entry.getValue();
								String queryLabel = "[SQL] " + queryID + " (" + queryLineNumber + ")";
								TrailNode queryNode = new TrailNode(queryLabel, javaFile.getAbsolutePath(), queryLineNumber, NodeType.QUERY);
								methodNode.addChild(queryNode);

								QueryInfo queryInfo = ibatisAnalyzer.findQueryInfo(ibatisDir, queryID);
								if (queryInfo != null) {
									File xmlFile = new File(queryInfo.getXmlFilePath());
									String xmlLabel = "[XML] " + xmlFile.getName() + " (" + queryInfo.getLineNumber() + ")";
									TrailNode xmlNode = new TrailNode(xmlLabel, queryInfo.getXmlFilePath(), queryInfo.getLineNumber(), NodeType.XML);
									queryNode.addChild(xmlNode);
								} else {
									TrailNode notFoundNode = new TrailNode("[XML] [쿼리 XML 파일을 찾을 수 없음]", "", 0, NodeType.XML);
									queryNode.addChild(notFoundNode);
								}
							}
						} else {
							// 메소드를 찾지 못했지만 Java 파일과 메소드명은 표시
							String methodLabel = "[Java] " + javaFile.getName();
							if (funcInfo.getMethodName() != null) {
								methodLabel += "." + funcInfo.getMethodName();
							}
							methodLabel += " (메소드 정의 없음)";
							TrailNode errorNode = new TrailNode(methodLabel, javaFile.getAbsolutePath(), 0, NodeType.JAVA_METHOD);
							funcNode.addChild(errorNode);
						}
					} else {
						TrailNode errorNode = new TrailNode("[Java] [Java 파일을 찾을 수 없음: " + funcInfo.getClassID() + "]", "", 0, NodeType.JAVA_METHOD);
						funcNode.addChild(errorNode);
					}
				}

				// 팝업 JSP 호출 감지 (pageID 패턴)
				if (funcInfo.getPopupPageID() != null) {
					String popupJspName = funcInfo.getPopupPageID() + ".jsp";
					File popupFile = findJspFileByName(jspDir, popupJspName);
					if (popupFile != null && popupFile.exists()) {
						TrailNode popupNode = analyzeJspFile(popupFile, jspDir, javaDir, ibatisDir, visitedJsps, 0);
						if (popupNode != null) {
							String popupLabel = popupNode.getLabel();
							// "[JSP] " 제거
							if (popupLabel.startsWith("[JSP] ")) {
								popupLabel = popupLabel.substring(6);
							}
							// 순번 제거
							if (popupLabel.matches("^\\d+\\.\\s+.*")) {
								popupLabel = popupLabel.replaceFirst("^\\d+\\.\\s+", "");
							}
							popupNode.setLabel("[Popup] " + popupLabel);
							popupNode.setType(NodeType.POPUP);
							funcNode.addChild(popupNode);
						}
					}
				}
			}
		}

		// DevExtreme 그리드 링크 분석
		List<GridLinkInfo> gridLinks = jspAnalyzer.parseGridLinks(jspFile);
		for (GridLinkInfo gridLink : gridLinks) {
			String gridLabel = "[Popup Grid] dataField: " + gridLink.getDataField() + ", " + gridLink.getCaption() + " (" + gridLink.getLineNumber() + ")";
			TrailNode gridNode = new TrailNode(gridLabel, jspFile.getAbsolutePath(), gridLink.getLineNumber(), NodeType.BUTTON);
			jspNode.addChild(gridNode);

			// clickCellGrid 핸들러에서 columnId 체크하는 부분 찾기
			Integer columnIdLine = jsAnalyzer.findClickCellHandler(jspFile, gridLink.getDataField());
			if (columnIdLine != null) {
				String columnIdLabel = "[JS] columnId == \"" + gridLink.getDataField() + "\" (" + columnIdLine + ")";
				TrailNode columnIdNode = new TrailNode(columnIdLabel, jspFile.getAbsolutePath(), columnIdLine, NodeType.FUNCTION);
				gridNode.addChild(columnIdNode);

				// 해당 columnId 블록 내부의 팝업 호출만 찾기 (첫 번째 팝업만)
				List<String> gridPopupPageIDs = jsAnalyzer.findPopupCallsInColumnIdBlock(jspFile, gridLink.getDataField(), columnIdLine);
				if (!gridPopupPageIDs.isEmpty()) {
					String popupPageID = gridPopupPageIDs.get(0); // 첫 번째 팝업만
					String popupJspName = popupPageID + ".jsp";
					File popupFile = findJspFileByName(jspDir, popupJspName);
					if (popupFile != null && popupFile.exists()) {
						TrailNode popupNode = analyzeJspFile(popupFile, jspDir, javaDir, ibatisDir, visitedJsps, 0);
						if (popupNode != null) {
							String popupLabel = popupNode.getLabel();
							if (popupLabel.startsWith("[JSP] ")) {
								popupLabel = popupLabel.substring(6);
							}
							if (popupLabel.matches("^\\d+\\.\\s+.*")) {
								popupLabel = popupLabel.replaceFirst("^\\d+\\.\\s+", "");
							}
							popupNode.setLabel("[Popup] " + popupLabel);
							popupNode.setType(NodeType.POPUP);
							columnIdNode.addChild(popupNode);
						}
					}
				}
			}
		}

		// 팝업 호출 검색
		List<String> popupJsps = jspAnalyzer.findPopupCalls(jspFile);
		for (String popupJspName : popupJsps) {
			File popupFile = findJspFileByName(jspDir, popupJspName);
			if (popupFile != null && popupFile.exists()) {
				TrailNode popupNode = analyzeJspFile(popupFile, jspDir, javaDir, ibatisDir, visitedJsps, 0);
				if (popupNode != null) {
					// 팝업의 경우 "[JSP] " 및 순번 제거하고 [Popup] 태그 추가
					String popupLabel = popupNode.getLabel();
					// "[JSP] " 제거
					if (popupLabel.startsWith("[JSP] ")) {
						popupLabel = popupLabel.substring(6);
					}
					// 순번 제거
					if (popupLabel.matches("^\\d+\\.\\s+.*")) {
						popupLabel = popupLabel.replaceFirst("^\\d+\\.\\s+", "");
					}
					popupNode.setLabel("[Popup] " + popupLabel);
					popupNode.setType(NodeType.POPUP);
					jspNode.addChild(popupNode);
				}
			}
		}

		return jspNode;
	}

	private File findJspFileByName(String jspDir, String jspName) {
		List<File> allJsps = jspAnalyzer.findAllJspFiles(jspDir);
		for (File jsp : allJsps) {
			if (jsp.getName().equals(jspName) || jsp.getName().contains(jspName)) {
				return jsp;
			}
		}
		return null;
	}

	private void openFileAtLine(String filePath, int lineNumber) {
		System.out.println("openFileAtLine 시작:");
		System.out.println("  filePath: " + filePath);
		System.out.println("  lineNumber: " + lineNumber);

		if (filePath == null || filePath.isEmpty()) {
			System.out.println("  filePath가 null이거나 비어있음. 종료.");
			return;
		}

		try {
			File file = new File(filePath);
			System.out.println("  파일 존재 여부: " + file.exists());
			if (!file.exists()) {
				System.out.println("  파일이 존재하지 않음. 종료.");
				return;
			}

			IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
			IFileStore fileStore = EFS.getLocalFileSystem().getStore(file.toURI());

			// 내부 텍스트 에디터로 명시적으로 열기
			String editorId;

			// XML 파일은 항상 텍스트 에디터로 열기 (라인 이동을 위해)
			if (file.getName().toLowerCase().endsWith(".xml")) {
				editorId = "org.eclipse.ui.DefaultTextEditor";
			} else {
				IEditorRegistry registry = PlatformUI.getWorkbench().getEditorRegistry();
				IEditorDescriptor descriptor = registry.getDefaultEditor(file.getName());

				// 기본 에디터가 없거나 외부 에디터인 경우 텍스트 에디터 사용
				if (descriptor == null || descriptor.getId().contains("external")) {
					editorId = "org.eclipse.ui.DefaultTextEditor";
				} else {
					editorId = descriptor.getId();
				}
			}

			System.out.println("  에디터 ID: " + editorId);

			FileStoreEditorInput input = new FileStoreEditorInput(fileStore);
			ITextEditor editor = (ITextEditor) page.openEditor(input, editorId);

			System.out.println("  에디터 열림: " + (editor != null));

			// 라인 이동
			if (editor != null && lineNumber > 0) {
				System.out.println("  라인 이동 시도: " + lineNumber);
				org.eclipse.jface.text.IDocument document = editor.getDocumentProvider().getDocument(editor.getEditorInput());
				int offset = document.getLineOffset(lineNumber - 1);
				editor.selectAndReveal(offset, 0);
				System.out.println("  라인 이동 완료");
			}
			System.out.println("openFileAtLine 완료");
		} catch (Exception e) {
			System.out.println("  예외 발생: " + e.getMessage());
			e.printStackTrace();
		}
	}

	private void loadPreferences() {
		IPreferenceStore store = Activator.getDefault().getPreferenceStore();
		String jspDir = store.getString(PREF_JSP_DIR);
		String javaDir = store.getString(PREF_JAVA_DIR);
		String ibatisDir = store.getString(PREF_IBATIS_DIR);
		String filter = store.getString(PREF_FILTER);

		if (jspDir != null && !jspDir.isEmpty()) {
			jspDirText.setText(jspDir);
		}
		if (javaDir != null && !javaDir.isEmpty()) {
			javaDirText.setText(javaDir);
		}
		if (ibatisDir != null && !ibatisDir.isEmpty()) {
			ibatisDirText.setText(ibatisDir);
		}
		if (filter != null && !filter.isEmpty()) {
			filterText.setText(filter);
		}

		// 저장된 트리 구조 복원
		if (memento != null) {
			IMemento treeMemento = memento.getChild("tree");
			if (treeMemento != null) {
				IMemento[] nodeMementos = treeMemento.getChildren("node");
				if (nodeMementos.length > 0) {
					List<TrailNode> nodes = new ArrayList<>();
					for (IMemento nodeMemento : nodeMementos) {
						TrailNode node = loadNodeFromMemento(nodeMemento);
						if (node != null) {
							nodes.add(node);
						}
					}

					if (!nodes.isEmpty()) {
						final TrailNode[] nodeArray = nodes.toArray(new TrailNode[0]);
						Display.getDefault().asyncExec(new Runnable() {
							@Override
							public void run() {
								lastAnalysisResult = nodeArray;
								// 필터 적용하여 트리에 표시
								applyFilter();
							}
						});
					}
				}
			}
		}
	}

	private void savePreferences() {
		IPreferenceStore store = Activator.getDefault().getPreferenceStore();
		store.setValue(PREF_JSP_DIR, jspDirText.getText().trim());
		store.setValue(PREF_JAVA_DIR, javaDirText.getText().trim());
		store.setValue(PREF_IBATIS_DIR, ibatisDirText.getText().trim());
		store.setValue(PREF_FILTER, filterText.getText().trim());
		store.setValue(PREF_AUTO_ANALYZE, true); // 분석 성공 시 자동 분석 플래그 설정
	}

	@Override
	public void saveState(IMemento memento) {
		super.saveState(memento);
		// 트리 구조 저장
		if (lastAnalysisResult != null && lastAnalysisResult.length > 0) {
			IMemento treeMemento = memento.createChild("tree");
			for (TrailNode node : lastAnalysisResult) {
				saveNodeToMemento(node, treeMemento.createChild("node"));
			}
		}
	}

	private void saveNodeToMemento(TrailNode node, IMemento memento) {
		memento.putString("label", node.getLabel());
		memento.putString("filePath", node.getFilePath());
		memento.putInteger("lineNumber", node.getLineNumber());
		memento.putString("type", node.getType().name());

		if (node.hasChildren()) {
			IMemento childrenMemento = memento.createChild("children");
			for (TrailNode child : node.getChildren()) {
				saveNodeToMemento(child, childrenMemento.createChild("node"));
			}
		}
	}

	private TrailNode loadNodeFromMemento(IMemento memento) {
		String label = memento.getString("label");
		String filePath = memento.getString("filePath");
		Integer lineNumber = memento.getInteger("lineNumber");
		String typeName = memento.getString("type");

		if (label == null || typeName == null) {
			return null;
		}

		NodeType type = NodeType.valueOf(typeName);
		TrailNode node = new TrailNode(label, filePath != null ? filePath : "",
										lineNumber != null ? lineNumber : 0, type);

		IMemento childrenMemento = memento.getChild("children");
		if (childrenMemento != null) {
			IMemento[] childMementos = childrenMemento.getChildren("node");
			for (IMemento childMemento : childMementos) {
				TrailNode child = loadNodeFromMemento(childMemento);
				if (child != null) {
					node.addChild(child);
				}
			}
		}

		return node;
	}

	@Override
	public void setFocus() {
		treeViewer.getControl().setFocus();
	}
}
