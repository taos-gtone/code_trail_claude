package com.taos.codetrail.model;

import java.util.ArrayList;
import java.util.List;

public class JavaMethodInfo {
	private String className;
	private String methodName;
	private int lineNumber;
	private List<String> queryIDs;

	public JavaMethodInfo(String className, String methodName, int lineNumber) {
		this.className = className;
		this.methodName = methodName;
		this.lineNumber = lineNumber;
		this.queryIDs = new ArrayList<>();
	}

	public String getClassName() {
		return className;
	}

	public void setClassName(String className) {
		this.className = className;
	}

	public String getMethodName() {
		return methodName;
	}

	public void setMethodName(String methodName) {
		this.methodName = methodName;
	}

	public int getLineNumber() {
		return lineNumber;
	}

	public void setLineNumber(int lineNumber) {
		this.lineNumber = lineNumber;
	}

	public List<String> getQueryIDs() {
		return queryIDs;
	}

	public void setQueryIDs(List<String> queryIDs) {
		this.queryIDs = queryIDs;
	}

	public void addQueryID(String queryID) {
		this.queryIDs.add(queryID);
	}
}
