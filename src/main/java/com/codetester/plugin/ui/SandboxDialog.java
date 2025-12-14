package com.codetester.plugin.ui;

import com.codetester.plugin.execution.MethodPsiAnalyzer;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import org.jetbrains.annotations.Nullable;
import com.intellij.psi.*;
import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SandboxDialog extends DialogWrapper {

    private JPanel mainPanel;
    private JPanel testListPanel;
    private JPanel mocksPanel; // Panel za funkcije/mockove
    private List<TestCase> testCases = new ArrayList<>();
    private Project project;
    private PsiMethod psiMethod; // Metoda pod testom
    private List<MockDefinition> globalMocks = new ArrayList<>(); // Lista funkcija za mockovanje

    private static final int TEST_ROW_HEIGHT = 40;
    private static final int TEST_ROW_WIDTH = 480;


    public SandboxDialog(@Nullable Project project) {

        super(project);
        this.project = project;
        setTitle("Method Sandbox");

        // 1. Analiza selektovane metode odmah pri otvaranju dijaloga
        psiMethod = MethodPsiAnalyzer.getSelectedMethod(project);

        if (psiMethod != null) {
            MethodPsiAnalyzer.AnalysisResult result = MethodPsiAnalyzer.analyze(psiMethod);

            // Kreiranje globalnih MockDefinition objekata na osnovu pozvanih funkcija
            result.calledFunctions.forEach((name, paramTypes) -> {
                // Koristimo Mapu methodCalls iz rezultata analize za return type
                String returnType = result.functionReturnTypes.getOrDefault(name, "void");

                MockDefinition mock = new MockDefinition(
                        name,
                        returnType, // return type of called function, pribavljeno iz analize
                        paramTypes,
                        psiMethod,
                        project
                );
                globalMocks.add(mock);
            });
        }

        init();
    }

    @Nullable
    @Override
    protected JComponent createCenterPanel() {
        // Promena layouta za vertikalno slaganje (Testovi iznad Mockova)
        mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));

        testListPanel = new JPanel();
        testListPanel.setLayout(new BoxLayout(testListPanel, BoxLayout.Y_AXIS));

        JScrollPane scrollPaneTests = new JScrollPane(testListPanel);
        scrollPaneTests.setPreferredSize(new Dimension(500, 300));
        mainPanel.add(scrollPaneTests);

        mainPanel.add(Box.createVerticalStrut(10)); // Odstojanje

        // --- 2. Function Mocks Panel (Donji panel) ---
        mocksPanel = (JPanel) createGlobalMocksPanel(); // Novi panel za funkcije/mockove
        JScrollPane scrollPaneMocks = new JScrollPane(mocksPanel);
        scrollPaneMocks.setPreferredSize(new Dimension(500, 200));
        mainPanel.add(scrollPaneMocks);

        // --- 3. Bottom buttons ---
        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton addTestButton = new JButton("Add Test");
        JButton runButton = new JButton("Run");

        addTestButton.addActionListener(e -> addTestCase());
        runButton.addActionListener(e -> runSelectedTests());

        buttonsPanel.add(addTestButton);
        buttonsPanel.add(runButton);

        mainPanel.add(buttonsPanel);

        return mainPanel;
    }

    // Metod za kreiranje panela sa funkcijama koje se mogu mockovati
    private JComponent createGlobalMocksPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createTitledBorder("Called Functions / Mocks Configuration"));

        // Kreiranje redova za svaku funkciju definisanu u globalMocks
        for (MockDefinition mock : globalMocks) {
            panel.add(createMockRow(mock));
        }

        return panel;
    }

    // Adaptacija metode createMockRow iz TestCaseEditDialog
    private JPanel createMockRow(MockDefinition mock) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));

        // Checkbox za omogucavanje/onemogucavanje mockovanja
        JCheckBox enable = new JCheckBox(mock.getMethodName());
        enable.setSelected(mock.isEnabled());
        enable.addActionListener(e ->
                mock.setEnabled(enable.isSelected())
        );

        // Dugme za konfiguraciju, koje otvara MockConfigDialog
        JButton configure = new JButton("Configure");
        configure.addActionListener(e ->
                new MockConfigDialog(mock).show() // Otvaranje zasebnog prozora
        );

        row.add(enable);
        row.add(configure);
        return row;
    }

    private void addTestCase() {
        PsiMethod psiMethod = MethodPsiAnalyzer.getSelectedMethod(project);

        if (psiMethod == null) return;

        MethodPsiAnalyzer.AnalysisResult result = MethodPsiAnalyzer.analyze(psiMethod);

        // Prosleđujemo strukturu parametara (Name -> Type)
        TestCase testCase = new TestCase("Test " + (testCases.size() + 1), result.parameters, psiMethod, project);

        // 2. Auto-create mocks (kao i pre)
        result.calledFunctions.forEach((name, paramTypes) -> {
            MockDefinition mock = new MockDefinition(
                    name,
                    result.functionReturnTypes.get(name),
                    paramTypes,
                    psiMethod,
                    project
            );
            testCase.addMock(mock);
        });

        testCases.add(testCase);

        // Otvara dijalog za novi test
        JPanel testRow = openNewTestDialog(testCase); // Modifikovan poziv

        if (testRow != null) {
            testListPanel.add(testRow);
            testListPanel.revalidate();
            testListPanel.repaint();
        }
    }

    private JPanel createTestRow(TestCase testCase) {
        JPanel row = new JPanel(new BorderLayout());

        row.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        Dimension fixedSize = new Dimension(TEST_ROW_WIDTH, TEST_ROW_HEIGHT);
        row.setPreferredSize(fixedSize);
        row.setMinimumSize(fixedSize);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, TEST_ROW_HEIGHT));

        JLabel nameLabel = new JLabel(testCase.getName());
        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD));
        nameLabel.setToolTipText(testCase.getName());

        JButton editButton = new JButton("Edit");
        editButton.addActionListener(e -> {
            openEditDialog(testCase, nameLabel);
        });

        row.add(nameLabel, BorderLayout.CENTER);
        row.add(editButton, BorderLayout.EAST);

        return row;
    }

    private void openEditDialog(TestCase testCase, JLabel nameLabel) {
        TestCaseEditDialog dialog = new TestCaseEditDialog(testCase);

        if (dialog.showAndGet()) {
            // Refresh UI after successful edit
            nameLabel.setText(testCase.getName());
            nameLabel.setToolTipText(testCase.getName());
            nameLabel.revalidate();
            nameLabel.repaint();
        }
    }

    private void runSelectedTests() {
        // Hackathon MVP:
        // run ALL test cases
        for (TestCase testCase : testCases) {
            System.out.println("Running: " + testCase.getName());
        }
    }

    private JPanel openNewTestDialog(TestCase newTest) {
        // TestCase newTest = new TestCase(""); // OVO JE IZBACENO

        TestCaseEditDialog dialog = new TestCaseEditDialog(newTest);

        if (dialog.showAndGet()) {
            // testCases.add(newTest); // Vec dodat u addTestCase()
            JPanel testRow = createTestRow(newTest);
            testListPanel.add(testRow);
            testListPanel.revalidate();
            testListPanel.repaint();
            return testRow;
        }

        return null;
    }
}
