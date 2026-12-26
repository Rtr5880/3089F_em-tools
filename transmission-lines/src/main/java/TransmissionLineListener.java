import org.apache.commons.math3.complex.Complex;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Locale;

/** Does the calculation when the button is pressed. */
public class TransmissionLineListener implements ActionListener {
    private final TransmissionLineGUI gui;

    public TransmissionLineListener(TransmissionLineGUI gui) {
        this.gui = gui;
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        try {
            TxLineCalculator line = gui.getLineType().create(gui.getMaterials(), gui.getFirstSize(), gui.getSecondSize());
            Load load = gui.getLoad();
            double f = gui.getFrequency(), length = gui.getLineLength();
            gui.showResults(describe(line, load, length, f), line, load, length, f);
        } catch (IllegalArgumentException e) {
            gui.showError(e.getMessage());
        }
    }

    static String describe(TxLineCalculator line, Load load, double length, double f) {
        Complex gamma = line.getPropagationConstant(f);
        double vswr = line.getVSWR(load, f);
        StringBuilder out = new StringBuilder("LINE PARAMETERS\n");
        row(out, "R'", Format.si(line.getResistancePerUnitLength(f), "Ω/m"));
        row(out, "L'", Format.si(line.getInductancePerUnitLength(), "H/m"));
        row(out, "G'", Format.si(line.getConductancePerUnitLength(), "S/m"));
        row(out, "C'", Format.si(line.getCapacitancePerUnitLength(), "F/m"));
        if (line instanceof Microstrip) {
            row(out, "Effective εr", String.format(Locale.US, "%.4f", ((Microstrip) line).getEffectivePermittivity()));
        }
        out.append("\nLINE PROPERTIES\n");
        row(out, "Propagation constant γ", String.format(Locale.US, "%.5g + j%.5g /m", gamma.getReal(), gamma.getImaginary()));
        row(out, "Attenuation", String.format(Locale.US, "%.4g dB/m", 20 / Math.log(10) * gamma.getReal()));
        row(out, "Characteristic impedance Z0", Format.complex(line.getCharacteristicImpedance(f), "Ω"));
        row(out, "Phase velocity up", String.format(Locale.US, "%.4e m/s (%.1f%% of light)", line.getPhaseVelocity(f),
            100 * line.getPhaseVelocity(f) / TxLineCalculator.SPEED_OF_LIGHT));
        row(out, "Wavelength λ", Format.si(line.getWavelength(f), "m"));

        out.append("\nLINE WITH LOAD\n");
        row(out, "Load impedance ZL", load.isOpen() ? "∞ (open circuit)" : Format.complex(load.impedanceAt(f), "Ω"));
        row(out, "Reflection coefficient Γ", Format.complex(line.getReflectionCoefficient(load, f), ""));
        row(out, "VSWR", Double.isInfinite(vswr) ? "∞ (everything is reflected)" : String.format(Locale.US, "%.4f", vswr));
        row(out, "Line length", String.format(Locale.US, "%s (%.4f λ)", Format.si(length, "m"), length / line.getWavelength(f)));
        row(out, "Input impedance Zin", Format.complex(line.getInputImpedance(load, length, f), "Ω"));
        return out.toString();
    }

    private static void row(StringBuilder out, String name, String value) {
        out.append(String.format("  %-28s %s%n", name, value));
    }
}
