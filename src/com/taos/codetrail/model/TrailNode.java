package com.taos.codetrail.model;

import java.util.ArrayList;
import java.util.List;

public class TrailNode {
	public enum NodeType {
		JSP,          // JSP 파일
		BUTTON,       // 버튼
		FUNCTION,     // JavaScript 함수
		JAVA_METHOD,  // Java 메소드
		QUERY,        // iBatis 쿼리 ID
		XML,          // XML 파일
		POPUP         // 팝업 JSP
	}

	private String label;
	private String filePath;
	private int lineNumber;
	private NodeType type;
	private List<TrailNode> children;
	private TrailNode parent;

	public TrailNode(String label, String filePath, int lineNumber, NodeType type) {
		this.label = label;
		this.filePath = filePath;
		this.lineNumber = lineNumber;
		this.type = type;
		this.children = new ArrayList<>();
	}

	public void addChild(TrailNode child) {
		child.parent = this;
		this.children.add(child);
	}

	public String getLabel() {
		return label;
	}

	public void setLabel(String label) {
		this.label = label;
	}

	public String getFilePath() {
		return filePath;
	}

	public void setFilePath(String filePath) {
		this.filePath = filePath;
	}

	public int getLineNumber() {
		return lineNumber;
	}

	public void setLineNumber(int lineNumber) {
		this.lineNumber = lineNumber;
	}

	public NodeType getType() {
		return type;
	}

	public void setType(NodeType type) {
		this.type = type;
	}

	public List<TrailNode> getChildren() {
		return children;
	}

	public void setChildren(List<TrailNode> children) {
		this.children = children;
	}

	public TrailNode getParent() {
		return parent;
	}

	public void setParent(TrailNode parent) {
		this.parent = parent;
	}

	public boolean hasChildren() {
		return children != null && !children.isEmpty();
	}
}
