package com.taos.codetrail.model;

public class FunctionInfo {
	private String functionName;
	private int lineNumber;
	private String classID;
	private String methodName;
	private String popupPageID;

	public FunctionInfo(String functionName, int lineNumber) {
		this.functionName = functionName;
		this.lineNumber = lineNumber;
	}

	public String getFunctionName() {
		return functionName;
	}

	public void setFunctionName(String functionName) {
		this.functionName = functionName;
	}

	public int getLineNumber() {
		return lineNumber;
	}

	public void setLineNumber(int lineNumber) {
		this.lineNumber = lineNumber;
	}

	public String getClassID() {
		return classID;
	}

	public void setClassID(String classID) {
		this.classID = classID;
	}

	public String getMethodName() {
		return methodName;
	}

	public void setMethodName(String methodName) {
		this.methodName = methodName;
	}

	public String getPopupPageID() {
		return popupPageID;
	}

	public void setPopupPageID(String popupPageID) {
		this.popupPageID = popupPageID;
	}
}
