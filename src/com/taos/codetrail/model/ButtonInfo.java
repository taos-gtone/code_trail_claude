package com.taos.codetrail.model;

public class ButtonInfo {
	private String buttonId;
	private String buttonName;
	private String functionName;
	private int lineNumber;

	public ButtonInfo(String buttonId, String buttonName, String functionName, int lineNumber) {
		this.buttonId = buttonId;
		this.buttonName = buttonName;
		this.functionName = functionName;
		this.lineNumber = lineNumber;
	}

	public String getButtonId() {
		return buttonId;
	}

	public void setButtonId(String buttonId) {
		this.buttonId = buttonId;
	}

	public String getButtonName() {
		return buttonName;
	}

	public void setButtonName(String buttonName) {
		this.buttonName = buttonName;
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
}
