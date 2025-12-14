package com.codetester.plugin.execution;

import com.intellij.openapi.project.Project;
import com.intellij.psi.*;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Map;
import java.lang.ProcessBuilder; // ProcessBuilder kao najbolja alternativa

public class JavaSandboxRunner {

    public static String run(PsiElement element, Project project, String[] argValues) throws Exception {

        PsiMethod method = (PsiMethod) element;

        if (method == null) {
            //System.out.println("VRACAM NULL");
            return null;

        }

        System.out.println("start analyzing");

        MethodPsiAnalyzer.AnalysisResult result = MethodPsiAnalyzer.analyze(method);

        System.out.println("Ended analyzing");

        StringBuilder sb = new StringBuilder();

        PsiFile psiFile = method.getContainingFile();
        if (psiFile instanceof PsiJavaFile javaFile && javaFile.getImportList() != null) {
            for (PsiImportStatement imp : javaFile.getImportList().getImportStatements()) {
                sb.append(imp.getText()).append("\n");
            }
            sb.append("\n");
        }
        sb.append("public class TempTest {\n");



        sb.append(method.getText()).append("\n"); // Original method (Samo f1)

        sb.append("public static ").append(result.returnType).append(" caller() {\n");

        int i = 0;

        for (Map.Entry entry : result.parameters.entrySet()) {

            String paramName = entry.getKey().toString();
            String paramType = entry.getValue().toString();

            // Add quotes for strings
            String value = argValues[i++];

            if (paramType.equals("String")) {
                value = "\"" + value + "\"";
            }

            // Deklaracija promenljive unutar caller() metode
            sb.append(paramType).append(" ").append(paramName).append(" = ").append(value).append(";\n");

        }

// Pozivanje originalne metode

        if (result.returnType.equals("void")) {
            sb.append(result.methodName).append("(");
            sb.append(String.join(", ", result.parameters.keySet())).append(");\n");
        } else {
            sb.append("return ").append(result.methodName).append("(");
            sb.append(String.join(", ", result.parameters.keySet())).append(");\n");
        }


        sb.append("}\n"); // Zatvara caller() metodu

// Main method

        sb.append("public static void main(String[] args) {\n");

        if (result.returnType.equals("void")) {
            sb.append("caller();\n");
        } else {
            sb.append("System.out.println(caller());\n");
        }
        sb.append("}\n");
        sb.append("}\n");

        System.err.println("Generated Source Code:\n" + sb.toString());

        String className = "TempTest";

        File tempFile = new File(System.getProperty("java.io.tmpdir"), className + ".java");

        try (FileWriter writer = new FileWriter(tempFile)) {
            writer.write(sb.toString());
        }

        System.setProperty("java.home", "C:\\Java\\jdk-17");

        System.out.println("Java Home: " + System.getProperty("java.home"));
        System.out.println("Java Version: " + System.getProperty("java.version"));

        //ProcessBuilder for manually calling compiler
        ProcessBuilder pb = new ProcessBuilder(
                "javac",
                tempFile.getAbsolutePath()
        );
        pb.inheritIO();
        Process p = pb.start();
        int compileResult = p.waitFor();

// Uklonjeni ToolProvider.getSystemJavaCompiler()

        System.err.println("Compilation Result Code: " + compileResult);

        if (compileResult != 0) throw new RuntimeException("Compilation failed");

// Load and execute
        URLClassLoader loader = URLClassLoader.newInstance(
                new URL[]{new File(System.getProperty("java.io.tmpdir")).toURI().toURL()}
        );

        Class cls = Class.forName(className, true, loader);
        Method main = cls.getMethod("main", String[].class);

// Capture output

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream ps = new PrintStream(baos);
        PrintStream oldOut = System.out;

        System.setOut(ps);

        main.invoke(null, (Object) new String[]{});

        System.out.flush();
        System.setOut(oldOut);

        String finalOutput = baos.toString();
        System.err.println("Final Captured Output: [" + finalOutput + "]");
        return finalOutput;
    }

}