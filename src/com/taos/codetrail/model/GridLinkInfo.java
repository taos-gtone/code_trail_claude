package com.taos.codetrail.model;

public class GridLinkInfo {
	private String dataField;
	private String caption;
	private int lineNumber;

	public GridLinkInfo(String dataField, String caption, int lineNumber) {
		this.dataField = dataField;
		this.caption = caption;
		this.lineNumber = lineNumber;
	}

	public String getDataField() {
		return dataField;
	}

	public void setDataField(String dataField) {
		this.dataField = dataField;
	}

	public String getCaption() {
		return caption;
	}

	public void setCaption(String caption) {
		this.caption = caption;
	}

	public int getLineNumber() {
		return lineNumber;
	}

	public void setLineNumber(int lineNumber) {
		this.lineNumber = lineNumber;
	}
}
