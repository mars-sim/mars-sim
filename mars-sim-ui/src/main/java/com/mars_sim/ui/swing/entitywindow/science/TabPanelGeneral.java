package com.mars_sim.ui.swing.entitywindow.science;

import java.awt.BorderLayout;

import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;

import com.mars_sim.core.EntityEvent;
import com.mars_sim.core.EntityListener;
import com.mars_sim.core.science.ScientificStudy;
import com.mars_sim.core.tool.Msg;
import com.mars_sim.ui.swing.ImageLoader;
import com.mars_sim.ui.swing.UIContext;
import com.mars_sim.ui.swing.components.AttributePanel;
import com.mars_sim.ui.swing.entitywindow.EntityTabPanel;
import com.mars_sim.ui.swing.utils.EntityLabel;
import com.mars_sim.ui.swing.utils.SwingHelper;

/**
 * Tab panel that displayed the basic properties of a Scientific Study.
 * This includes the topics.
 */
class TabPanelGeneral extends EntityTabPanel<ScientificStudy> implements EntityListener {

	private JProgressBar progress;
	private DefaultListModel<String> topics;

    TabPanelGeneral(ScientificStudy study, UIContext context) {
		super(
			GENERAL_TITLE,
			ImageLoader.getIconByName(GENERAL_ICON),		
			GENERAL_TOOLTIP,
			context, study, false
		);
    }

    @Override
	protected void buildUI(JPanel content) {

        var study = getEntity();

		// Prepare spring layout info panel.
		AttributePanel infoPane = new AttributePanel();
		
		content.add(infoPane, BorderLayout.NORTH);
		infoPane.addTextField(Msg.getString("entity.name"), study.getName(), null);
		infoPane.addTextField(Msg.getString("scientificstudy.science"), study.getScience().getName(), null);
		infoPane.addTextField(Msg.getString("scientificstudy.level"), Integer.toString(study.getDifficultyLevel()), null);
		infoPane.addTextField(Msg.getString("scientificstudy.phase"), study.getPhase().getName(), null);
		
		infoPane.addLabelledItem(Msg.getString("scientificstudy.lead"),
									new EntityLabel(study.getPrimaryResearcher(), getContext()));

		progress = new JProgressBar(0, 100);
		progress.setStringPainted(true);
		infoPane.addLabelledItem(Msg.getString("scientificstudy.completed"), progress);

		// Topics block
		var topicsPanel = new JPanel(new BorderLayout());
		topicsPanel.setBorder(SwingHelper.createLabelBorder(Msg.getString("scientificstudy.topics")));
		content.add(topicsPanel, BorderLayout.CENTER);
		topics = new DefaultListModel<>();
		var topicsList = new JList<>(topics);
		topicsPanel.add(new JScrollPane(topicsList), BorderLayout.CENTER);

		updateProgress();
		updateTopics();
	}

	private void updateProgress() {
		var study = getEntity();
		int percent = (int)(study.getPhaseProgress() * 100D);
		progress.setValue(percent);
		progress.setString(percent + "%");
	}

	private void updateTopics() {
		var study = getEntity();
		
		topics.clear();
		study.getTopic().stream().forEach(t -> topics.addElement(t));
	}

	@Override
	public void entityUpdate(EntityEvent event) {
		updateProgress();
		if (ScientificStudy.PHASE_CHANGE_EVENT.equals(event.getType())) {
			updateTopics();
		}
	}
}
