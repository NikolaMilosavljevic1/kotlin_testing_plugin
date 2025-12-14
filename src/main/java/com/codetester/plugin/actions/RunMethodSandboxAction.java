package com.codetester.plugin.actions;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;

import com.codetester.plugin.ui.SandboxDialog;

public class RunMethodSandboxAction extends AnAction {

    @Override
    public void actionPerformed(AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) return;

        // Open the sandbox dialog
        SandboxDialog dialog = new SandboxDialog(project);
        dialog.showAndGet();
    }

    @Override
    public void update(AnActionEvent e) {
        Project project = e.getProject();
        e.getPresentation().setEnabledAndVisible(project != null); // only enable action if project is open
    }
}
