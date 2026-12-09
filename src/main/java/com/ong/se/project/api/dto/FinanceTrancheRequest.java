// DTO applicatif chaine financiere : tranche de convention (B31).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;

public class FinanceTrancheRequest {

	private String id;
	private String label;
	private String expectedDate;
	private BigDecimal amount;
	private String receivedDate;

	public FinanceTrancheRequest() {
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getLabel() {
		return label;
	}

	public void setLabel(String label) {
		this.label = label;
	}

	public String getExpectedDate() {
		return expectedDate;
	}

	public void setExpectedDate(String expectedDate) {
		this.expectedDate = expectedDate;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public String getReceivedDate() {
		return receivedDate;
	}

	public void setReceivedDate(String receivedDate) {
		this.receivedDate = receivedDate;
	}
}
