import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Locale;

/** Runs the wizard when its button is pressed and writes up the result. */
public class MatchingWizardListener implements ActionListener {
    private final MatchingWizardGUI gui;

    public MatchingWizardListener(MatchingWizardGUI gui) {
        this.gui = gui;
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        try {
            MatchingWizard wizard = new MatchingWizard(gui.getZ0(), gui.getZL(), gui.getF0(),
                gui.getEpsilon(), gui.getSubstrateHeight(), gui.getGoal());
            gui.showResults(describe(wizard), wizard.getRanked());
            gui.showRanking(wizard);
        } catch (IllegalArgumentException e) {
            gui.showError(e);
        }
    }

    static String describe(MatchingWizard wizard) {
        MatchingSolution best = wizard.getBest();
        if (best == null) return wizard.getNetworks().get(0).getMessage();

        StringBuilder output = new StringBuilder();
        output.append(String.format(Locale.US, "RECOMMENDED: %s (score %.0f out of 100)%n", best.getName(), wizard.score(best)));
        output.append(best.getDetails());
        output.append("  Bandwidth (SWR < 2): ").append(RF.si(best.getBandwidth(), "Hz")).append("\n\n");
        output.append("ALL OPTIONS\n\n");
        for (MatchingNetwork network : wizard.getNetworks()) output.append(network.getOutput()).append("\n");
        return output.toString();
    }
}
