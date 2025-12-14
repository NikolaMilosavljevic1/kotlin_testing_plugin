package com.codetester.plugin.ui;

import com.codetester.plugin.execution.JavaSandboxRunner;
import com.intellij.openapi.ui.DialogWrapper;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class TestCaseEditDialog extends DialogWrapper {

    private final TestCase testCase;
    private JTextField nameField;
    private JTextField outputField;
    private final List<JTextField> inputFields = new ArrayList<>();
    private JButton generateButton;
    private JPanel mocksPanel;

    public TestCaseEditDialog(TestCase testCase) {
        super(true);
        this.testCase = testCase;
        setTitle("Edit Test Case: " + testCase.getName());
        init();
    }

    @Nullable
    @Override
    protected JComponent createCenterPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        // 1. Test Name field
        nameField = new JTextField(testCase.getName(), 40);
        nameField.setBorder(BorderFactory.createTitledBorder("Test Name"));
        panel.add(nameField);
        panel.add(Box.createVerticalStrut(10));

        // 2. Input Parameter Fields (Dynamic based on method signature)
        JPanel inputPanel = new JPanel();
        inputPanel.setLayout(new BoxLayout(inputPanel, BoxLayout.Y_AXIS));
        inputPanel.setBorder(BorderFactory.createTitledBorder("Input Parameters"));

        // Uzimanje definicije parametara iz TestCase
        for (Map.Entry<String, String> entry : testCase.getMainMethodParameters().entrySet()) {
            String paramName = entry.getKey();
            String paramType = entry.getValue();

            JTextField field = new JTextField(20);
            field.setBorder(BorderFactory.createTitledBorder(paramName + " (" + paramType + ")"));

            // Postavljanje prethodno unetih vrednosti ako postoje
            if (testCase.getParameterValues().size() > inputFields.size()) {
                field.setText(testCase.getParameterValues().get(inputFields.size()));
            }

            inputFields.add(field);
            inputPanel.add(field);
        }

        panel.add(inputPanel);
        panel.add(Box.createVerticalStrut(15));

        // 3. Generate/Run button and Output Field
        JPanel executionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        generateButton = new JButton("Generate Output");
        generateButton.addActionListener(e -> runAndDisplayOutput());
        executionPanel.add(generateButton);

        outputField = new JTextField(testCase.getExecutionOutput());
        outputField.setEditable(false);
        outputField.setBorder(BorderFactory.createTitledBorder("Result"));

        panel.add(executionPanel);
        panel.add(outputField);
        panel.add(Box.createVerticalStrut(15));

        // 4. Mocks Panel
        mocksPanel = (JPanel) createMocksPanel();
        panel.add(mocksPanel);

        return panel;
    }

    private void runAndDisplayOutput() {
        try {
            // 1. Build parameter values from user input
            // Pretpostavljamo da je 'inputFields' lista JTextField-ova sa unesenim parametrima
            String[] paramValues = inputFields.stream()
                    .map(JTextField::getText)
                    .toArray(String[]::new);

            com.intellij.psi.PsiMethod methodUnderTest = testCase.getPsiMethod();
            com.intellij.openapi.project.Project currentProject = testCase.getProject();

            // Osiguravamo da su reference dostupne pre pokretanja
            if (methodUnderTest == null || currentProject == null) {
                throw new IllegalStateException("Method or project context is missing.");
            }

            String output = com.codetester.plugin.execution.JavaSandboxRunner.run(methodUnderTest, currentProject, paramValues);


            outputField.setText(output);
            testCase.setExecutionOutput(output);

        } catch (Exception e) {
            JOptionPane.showMessageDialog(
                    getContentPanel(),
                    "Error running method: " + e.getMessage(),
                    "Execution Error",
                    JOptionPane.ERROR_MESSAGE
            );
            e.printStackTrace();
        }
    }

    @Override
    protected void doOKAction() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(
                    getContentPanel(),
                    "Test name cannot be empty",
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        testCase.setName(name);

        List<String> currentValues = inputFields.stream()
                .map(JTextField::getText)
                .collect(Collectors.toList());
        testCase.setParameterValues(currentValues);

        super.doOKAction();
    }


    private JPanel createMockRow(MockDefinition mock) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JCheckBox enable = new JCheckBox(mock.getMethodName());
        enable.setSelected(mock.isEnabled());
        enable.addActionListener(e ->
                mock.setEnabled(enable.isSelected())
        );

        JButton configure = new JButton("Configure");
        configure.addActionListener(e ->
                new MockConfigDialog(mock).showAndGet()
        );

        row.add(enable);
        row.add(configure);
        return row;
    }

    private JComponent createMocksPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createTitledBorder("Function Mocks"));

        for (MockDefinition mock : testCase.getMocks().values()) {
            panel.add(createMockRow(mock));
        }

        return panel;
    }
}