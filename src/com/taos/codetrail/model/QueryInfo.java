package com.taos.codetrail.model;

public class QueryInfo {
	private String queryID;
	private String xmlFilePath;
	private int lineNumber;

	public QueryInfo(String queryID, String xmlFilePath, int lineNumber) {
		this.queryID = queryID;
		this.xmlFilePath = xmlFilePath;
		this.lineNumber = lineNumber;
	}

	public String getQueryID() {
		return queryID;
	}

	public void setQueryID(String queryID) {
		this.queryID = queryID;
	}

	public String getXmlFilePath() {
		return xmlFilePath;
	}

	public void setXmlFilePath(String xmlFilePath) {
		this.xmlFilePath = xmlFilePath;
	}

	public int getLineNumber() {
		return lineNumber;
	}

	public void setLineNumber(int lineNumber) {
		this.lineNumber = lineNumber;
	}
}
