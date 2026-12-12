/*
 * Mars Simulation Project
 * TabPanelCredit.java
 * @date 2026-11-22
 */
package com.mars_sim.ui.swing.entitywindow.authority;

import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.TableModel;

import com.mars_sim.core.authority.Authority;
import com.mars_sim.core.goods.CreditEvent;
import com.mars_sim.core.goods.CreditListener;
import com.mars_sim.core.tool.Msg;
import com.mars_sim.ui.swing.ImageLoader;
import com.mars_sim.ui.swing.UIContext;
import com.mars_sim.ui.swing.components.AbstractEnhancedTableModel;
import com.mars_sim.ui.swing.components.ColumnSpec;
import com.mars_sim.ui.swing.entitywindow.EntityTableTabPanel;
import com.mars_sim.ui.swing.utils.EntityModel;
import com.mars_sim.ui.swing.utils.NamedListCellRenderer;
import com.mars_sim.ui.swing.utils.StatefulComponent;
import com.mars_sim.ui.swing.utils.SwingHelper;

@SuppressWarnings("serial")
class TabPanelCredit extends EntityTableTabPanel<Authority> {

	private static final String CREDIT_ICON = "credit";

	public TabPanelCredit(Authority authority, UIContext context) {
		super(
			Msg.getString("TabPanelCredit.title"),
			ImageLoader.getIconByName(CREDIT_ICON), null,
			authority, context
		);
	}

	/**
	 * Build a panel provides control to add or reduce the credit for another authority
	 */
	@Override
	protected JPanel createInfoPanel() {
		var panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
		panel.setBorder(SwingHelper.createLabelBorder("Change Credit"));
		var thisAuthority = getEntity();

		var factory = getContext().getSimulation().getConfig().getReportingAuthorityFactory();
		var others = factory.getKnownItems().stream()
				.filter(a -> !a.equals(thisAuthority))
				.sorted(Comparator.comparing(Authority::getName))
				.toArray(Authority[]::new);
		var authorityCB = new JComboBox<Authority>(others);
		authorityCB.setRenderer(new NamedListCellRenderer());
		panel.add(authorityCB);

		var amountSpinner = new JSpinner(new SpinnerNumberModel(0, -500, 500,10));
		panel.add(amountSpinner);

		var applyButton = new JButton("Apply");
		applyButton.setToolTipText("Add the amount to, or subtract it from, the credit with the selected authority");
		applyButton.addActionListener(e -> {
			var selected = (Authority) authorityCB.getSelectedItem();
			if (selected != null) {
				var amount = ((Number) amountSpinner.getValue()).doubleValue();
				var credit = thisAuthority.getCreditManager();
				credit.setCredit(selected, credit.getCredit(selected) + amount);
			}
		});
		panel.add(applyButton);
		return panel;
	}

	@Override
	protected TableModel createModel() {
		return new CreditTableModel(getEntity());
	}

	private static class CreditTableModel extends AbstractEnhancedTableModel
						implements CreditListener, EntityModel, StatefulComponent {

		private static final ColumnSpec AUTHORITY_COL = new ColumnSpec(Msg.getString("authority.singular"), String.class);
		private static final ColumnSpec CREDIT_COL = new ColumnSpec(Msg.getString("TabPanelCredit.column.credit"), Double.class, ColumnSpec.STYLE_DIGIT2);

		private final List<Authority> authorities = new ArrayList<>();
		private final Authority thisAuthority;

		private CreditTableModel(Authority thisAuthority) {
			super(AUTHORITY_COL, CREDIT_COL);
			this.thisAuthority = thisAuthority;

			refreshAuthorities();

			thisAuthority.getCreditManager().addListener(this);
		}

		private void refreshAuthorities() {
			authorities.clear();
			authorities.addAll(thisAuthority.getCreditManager().getCreditMap().keySet());
			authorities.removeIf(thisAuthority::equals);
		}

		@Override
		public int getRowCount() {
			return authorities.size();
		}

		@Override
		public Object getValueAt(int row, int column) {
			Authority authority = authorities.get(row);
			return switch (column) {
				case 0 -> authority.getName();
				case 1 -> thisAuthority.getCreditManager().getCredit(authority);
				default -> null;
			};
		}

		@Override
		public void creditUpdate(CreditEvent event) {
			SwingHelper.runInEDT(() -> {
				refreshAuthorities();
				fireTableDataChanged();
			});
		}

		@Override
		public void release() {
			thisAuthority.getCreditManager().removeListener(this);
		}

		@Override
		public Authority getAssociatedEntity(int row) {
			return authorities.get(row);
		}
	}
}
