package ui;

import utils.FileUtils;
import utils.TextUtils;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ItemEvent;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import javax.crypto.AEADBadTagException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

// One shared panel is used twice, with a different operation in each tab.
public class OperationPanel extends JPanel {
    private final boolean encrypt;
    private final JTextArea input = new JTextArea(3, 30);
    private final JTextArea output = new JTextArea(3, 30);
    private final JPasswordField password = new Theme.PasswordField(20);
    private final Theme.Toggle textMode = new Theme.Toggle("Text", 13, 16, 6);
    private final Theme.Toggle fileMode = new Theme.Toggle("File", 13, 16, 6);
    private final CardLayout cards = new CardLayout();
    private final JPanel modes = new JPanel(cards);
    private final JTextField filePath = new Theme.Field(20);
    private final Theme.Button action = new Theme.Button("Encrypt", true);
    private final JButton copy = new Theme.Button("Copy output", false);
    private final JButton save = new Theme.Button("Save output", false);
    private final JButton browse = new Theme.Button("Browse\u2026", false);
    private final JLabel status = new JLabel("Ready");
    private Path selectedFile;

    public OperationPanel(boolean encrypt) {
        this.encrypt = encrypt;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));
        action.setText(encrypt ? "Encrypt" : "Decrypt");

        ButtonGroup group = new ButtonGroup();
        group.add(textMode);
        group.add(fileMode);
        textMode.setSelected(true);
        textMode.addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED) {
                cards.show(modes, "text");
            }
        });
        fileMode.addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED) {
                cards.show(modes, "file");
            }
        });

        JPanel modeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        modeRow.setOpaque(false);
        modeRow.add(Theme.label("Input type", 12, true, Theme.MUTED));
        modeRow.add(Box.createHorizontalStrut(12));
        Theme.RoundedPanel modeTrack = Theme.tinted(
                new FlowLayout(FlowLayout.LEFT, 4, 3), Theme.TRACK, 14);
        modeTrack.add(textMode);
        modeTrack.add(fileMode);
        modeRow.add(modeTrack);
        add(modeRow, BorderLayout.NORTH);

        modes.setOpaque(false);
        modes.add(createTextPanel(), "text");
        modes.add(createFilePanel(), "file");
        add(modes, BorderLayout.CENTER);

        add(createControls(), BorderLayout.SOUTH);
        action.addActionListener(e -> runOperation());
        password.addActionListener(e -> action.doClick());
    }

    private JPanel createTextPanel() {
        input.setLineWrap(true);
        input.setWrapStyleWord(true);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        output.setEditable(false);

        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 12));
        panel.setOpaque(false);

        Theme.RoundedPanel inputCard = Theme.card(new BorderLayout(0, 8));
        inputCard.add(Theme.label(
                encrypt ? "Plaintext" : "Encrypted text (Base64)",
                13, true, Theme.TEXT), BorderLayout.NORTH);
        inputCard.add(new Theme.TextBox(input), BorderLayout.CENTER);

        Theme.RoundedPanel outputCard = Theme.card(new BorderLayout(0, 8));
        JPanel outputHeader = new JPanel(new BorderLayout(8, 0));
        outputHeader.setOpaque(false);
        outputHeader.add(Theme.label(
                encrypt ? "Encrypted text (Base64)" : "Recovered plaintext",
                13, true, Theme.TEXT), BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        copy.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                    new StringSelection(output.getText()), null);
            setStatus("Output copied.", Theme.SUCCESS);
        });
        save.addActionListener(e -> saveText());
        buttons.add(copy);
        buttons.add(save);
        outputHeader.add(buttons, BorderLayout.EAST);
        outputCard.add(outputHeader, BorderLayout.NORTH);
        outputCard.add(new Theme.TextBox(output), BorderLayout.CENTER);

        panel.add(inputCard);
        panel.add(outputCard);
        if (encrypt) {
            output.setFont(Theme.mono(13));
            output.setRows(2);
        } else {
            input.setFont(Theme.mono(13));
            input.setRows(2);
        }
        return panel;
    }

    private JPanel createFilePanel() {
        JPanel container = new JPanel();
        container.setOpaque(false);
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));

        Theme.RoundedPanel panel = Theme.card(new BorderLayout(0, 12));
        JPanel picker = new JPanel(new BorderLayout(8, 8));
        picker.setOpaque(false);
        picker.add(Theme.label(encrypt ? "Choose any file" : "Choose a CRYPT file",
                13, true, Theme.TEXT), BorderLayout.NORTH);
        filePath.setEditable(false);
        picker.add(filePath, BorderLayout.CENTER);
        picker.add(browse, BorderLayout.EAST);
        browse.addActionListener(e -> chooseInput());
        panel.add(picker, BorderLayout.NORTH);

        Theme.RoundedPanel note = Theme.tinted(new BorderLayout(),
                Theme.ACCENT_SOFT, 12);
        note.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel noteText = new JLabel("<html><b>Up to 64 MiB.</b> "
                + "You'll choose a new output file when you start.<br>"
                + "Existing files are never overwritten.</html>");
        noteText.setFont(Theme.font(12));
        noteText.setForeground(Theme.MUTED);
        note.add(noteText, BorderLayout.CENTER);
        panel.add(note, BorderLayout.CENTER);

        panel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                panel.getPreferredSize().height));
        container.add(Box.createVerticalGlue());
        container.add(panel);
        container.add(Box.createVerticalGlue());
        return container;
    }

    private JPanel createControls() {
        Theme.RoundedPanel panel = Theme.card(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        JPanel passwordHeader = new JPanel(new BorderLayout());
        passwordHeader.setOpaque(false);
        passwordHeader.add(Theme.label("Password", 13, true, Theme.TEXT),
                BorderLayout.WEST);
        passwordHeader.add(Theme.label("Derives the AES key \u00B7 never stored",
                12, false, Theme.MUTED), BorderLayout.EAST);
        passwordHeader.setAlignmentX(LEFT_ALIGNMENT);
        passwordHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                passwordHeader.getPreferredSize().height));
        stack.add(passwordHeader);
        stack.add(Box.createVerticalStrut(6));

        password.setAlignmentX(LEFT_ALIGNMENT);
        password.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        stack.add(password);
        stack.add(Box.createVerticalStrut(10));

        action.setAlignmentX(LEFT_ALIGNMENT);
        action.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        stack.add(action);
        stack.add(Box.createVerticalStrut(6));

        status.setFont(Theme.font(12));
        status.setForeground(Theme.MUTED);
        status.setAlignmentX(LEFT_ALIGNMENT);
        status.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                status.getPreferredSize().height));
        stack.add(status);

        panel.add(stack, BorderLayout.CENTER);
        return panel;
    }

    private void setStatus(String text, Color color) {
        status.setText(text);
        status.setForeground(color);
    }

    private void saveText() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File(encrypt ? "encrypted.txt" : "decrypted.txt"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                FileUtils.saveNewFile(chooser.getSelectedFile().toPath(),
                        output.getText().getBytes(StandardCharsets.UTF_8));
                setStatus("Text saved.", Theme.SUCCESS);
            } catch (IOException e) {
                showError(e instanceof FileAlreadyExistsException
                        ? "Output already exists. Choose a different filename." : e.toString());
            }
        }
    }

    private void chooseInput() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            selectedFile = chooser.getSelectedFile().toPath();
            filePath.setText(selectedFile.toString());
        }
    }

    private Path chooseOutput() {
        String name = selectedFile.getFileName().toString();
        String newName = encrypt ? name + ".crypt" :
                (name.endsWith(".crypt") && name.length() > 6
                        ? name.substring(0, name.length() - 6) : name + ".decrypted");
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(selectedFile.toAbsolutePath().resolveSibling(newName).toFile());
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            return chooser.getSelectedFile().toPath();
        }
        return null;
    }

    private void runOperation() {
        boolean isText = textMode.isSelected();
        char[] secret = password.getPassword();
        if (secret.length == 0) {
            showError("Enter a password.");
            return;
        }
        Path target = null;
        if (!isText) {
            if (selectedFile == null) {
                Arrays.fill(secret, '\0');
                showError("Choose an input file first.");
                return;
            }
            target = chooseOutput();
            if (target == null) {
                Arrays.fill(secret, '\0');
                return;
            }
        }
        final Path destination = target;
        final Path source = selectedFile;
        final String text = input.getText();
        password.setText("");
        output.setText("");
        setBusy(true);
        setStatus(encrypt ? "Encrypting..." : "Decrypting...", Theme.ACCENT);

        // Run the expensive work off the Swing event thread to keep the UI responsive.
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                try {
                    if (isText) {
                        return encrypt ? TextUtils.encryptText(text, secret)
                                : TextUtils.decryptText(text, secret);
                    }
                    FileUtils.processFile(source, destination, secret, encrypt);
                    return "";
                } finally {
                    Arrays.fill(secret, '\0');
                }
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    String result = get();
                    if (isText) {
                        output.setText(result);
                        output.setCaretPosition(0);
                        setStatus("Done.", Theme.SUCCESS);
                    } else {
                        setStatus("File saved.", Theme.SUCCESS);
                        JOptionPane.showMessageDialog(OperationPanel.this,
                                "Saved to:\n" + destination.toAbsolutePath());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Operation interrupted.");
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (cause instanceof AEADBadTagException) {
                        showError("Wrong password or encrypted data has been modified.");
                    } else if (cause instanceof FileAlreadyExistsException) {
                        showError("Output already exists. Choose a different filename.");
                    } else if (cause instanceof CharacterCodingException) {
                        showError("The decrypted data is not valid UTF-8 text.");
                    } else {
                        showError(cause.getMessage() == null ? cause.toString() : cause.getMessage());
                    }
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        action.setEnabled(!busy);
        textMode.setEnabled(!busy);
        fileMode.setEnabled(!busy);
        browse.setEnabled(!busy);
        input.setEditable(!busy);
        password.setEnabled(!busy);
        copy.setEnabled(!busy);
        save.setEnabled(!busy);
    }

    private void showError(String message) {
        setStatus("Operation failed.", Theme.DANGER);
        JOptionPane.showMessageDialog(this, message, "Crypt", JOptionPane.ERROR_MESSAGE);
    }
}
