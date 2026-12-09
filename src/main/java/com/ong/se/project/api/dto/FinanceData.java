// DTO applicatif chaine financiere : reponse finance d'un projet (funders, lines, commitments, expenses).
package com.ong.se.project.api.dto;

import java.util.List;

public record FinanceData(
		List<FinanceConventionView> funders,
		List<FinanceBudgetLineView> lines,
		List<FinanceCommitmentView> commitments,
		List<FinanceExpenseView> expenses) {

	public static FinanceData of(List<FinanceConventionView> funders, List<FinanceBudgetLineView> lines,
			List<FinanceCommitmentView> commitments, List<FinanceExpenseView> expenses) {
		return new FinanceData(funders, lines, commitments, expenses);
	}
}
