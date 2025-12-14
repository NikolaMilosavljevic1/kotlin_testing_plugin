package com.codetester.plugin.ui;

import com.codetester.plugin.execution.JavaSandboxRunner;
import com.intellij.openapi.ui.DialogWrapper;
import javax.swing.*;
import java.util.ArrayList;
import com.intellij.openapi.project.Project;
import java.awt.event.ActionEvent;

public class MockConfigDialog extends DialogWrapper {

    private final MockDefinition mock;

    private JTextField outputField;

    public MockConfigDialog(MockDefinition mock) {

        super((Project) null, true);

        this.mock = mock;

        setTitle("Mock " + mock.getMethodName());

        if (mock.getReturnValue() != null) {
            outputField = new JTextField(mock.getReturnValue());
        } else {
            outputField = new JTextField();
        }

        init(); // Sada je outputField sigurno inicijalizovan pre nego sto se createCenterPanel pozove
    }

    @Override
    protected JComponent createCenterPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        outputField.setBorder(
                BorderFactory.createTitledBorder("Return Value (" + mock.getReturnType() + ")")
        );

        // Dugme "Confirm Return Value"
        JButton confirmButton = new JButton("Confirm Return Value");
        confirmButton.addActionListener(e -> setOutputAndClose());

        panel.add(outputField);
        panel.add(confirmButton);

        return panel;
    }

    // Privatna metoda za postavljanje izlazne vrednosti i zatvaranje dijaloga
    private void setOutputAndClose() {
        String output = outputField.getText();
        mock.setReturnValue(output);
        close(DialogWrapper.OK_EXIT_CODE);
    }

    // Override-ujemo doOKAction da osiguramo da se vrednost postavi cak i ako korisnik pritisne Enter
    @Override
    protected void doOKAction() {
        mock.setReturnValue(outputField.getText());
        super.doOKAction();
    }

}