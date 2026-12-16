package org.example.services.scorers.impl;

import org.example.domain.score.ABC;
import org.example.domain.score.Score;
import org.example.domain.score.impl.ABCScore;
import org.example.services.scorers.ClassScorerAnalyzer;

import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeModel;
import java.lang.classfile.Instruction;
import java.lang.classfile.instruction.BranchInstruction;
import java.lang.classfile.instruction.InvokeDynamicInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.LookupSwitchInstruction;
import java.lang.classfile.instruction.StoreInstruction;
import java.lang.classfile.instruction.TableSwitchInstruction;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

public class ABCScoreAnalyzerClass implements ClassScorerAnalyzer<ABC> {
    @Override
    public Score<ABC> compute(JarFile analyzedProject) throws IOException {
        Enumeration<JarEntry> enumeration = analyzedProject.entries();
        ABCScore abcScore = new ABCScore();
        while (enumeration.hasMoreElements()) {
            JarEntry entry = enumeration.nextElement();
            if (entry.isDirectory() || !entry.getName().endsWith(".class")) {
                continue;
            }
            try (InputStream inputStream = analyzedProject.getInputStream(entry)) {
                byte[] bytes = inputStream.readAllBytes();
                ClassModel classModel = ClassFile.of().parse(bytes);
                for (var method : classModel.methods()) {
                    if (method.code().isEmpty()) {
                        continue;
                    }

                    CodeModel code = method.code().get();
                    int methodAssignments = 0;
                    int methodBranches = 0;
                    int methodConditions = 0;
                    for (CodeElement codeElement : code.elementList()) {
                        if (codeElement instanceof Instruction instruction) {
                            switch (instruction) {
                                case StoreInstruction _ -> methodAssignments++;
                                case InvokeDynamicInstruction _, InvokeInstruction _ -> methodBranches++;
                                case TableSwitchInstruction _, LookupSwitchInstruction _ -> methodConditions++;
                                case BranchInstruction branchInstruction when branchInstruction.opcode().name().startsWith("IF") ->
                                        methodConditions++;
                                default -> {
                                }
                            }
                        }
                    }

                    abcScore.updateScore(new ABC(methodAssignments, methodBranches, methodConditions));
                }
            }
        }

        return abcScore;
    }

    public Map<String, ABC> computeForClasses(JarFile analyzedProject) throws IOException {
        Enumeration<JarEntry> enumeration = analyzedProject.entries();
        Map<String, ABC> abcByClass = new HashMap<>();
        while (enumeration.hasMoreElements()) {
            JarEntry entry = enumeration.nextElement();
            if (entry.getName().endsWith(".class")) {
                try (InputStream inputStream = analyzedProject.getInputStream(entry)) {
                    ABCScore abcScore = new ABCScore();
                    byte[] bytes = inputStream.readAllBytes();
                    ClassModel classModel = ClassFile.of().parse(bytes);
                    for (var method : classModel.methods()) {
                        if (method.code().isEmpty()) {
                            continue;
                        }

                        CodeModel code = method.code().get();
                        int methodAssignments = 0;
                        int methodBranches = 0;
                        int methodConditions = 0;
                        for (CodeElement codeElement : code.elementList()) {
                            if (codeElement instanceof Instruction instruction) {
                                switch (instruction) {
                                    case StoreInstruction _ -> methodAssignments++;
                                    case InvokeDynamicInstruction _, InvokeInstruction _ -> methodBranches++;
                                    case TableSwitchInstruction _, LookupSwitchInstruction _ -> methodConditions++;
                                    case BranchInstruction branchInstruction when branchInstruction.opcode().name().startsWith("IF") ->
                                            methodConditions++;
                                    default -> {
                                    }
                                }
                            }
                        }
                        abcScore.updateScore(new ABC(methodAssignments, methodBranches, methodConditions));
                    }
                    abcByClass.put(entry.getRealName(), abcScore.getResult());
                }
            }
        }

        return abcByClass;
    }
}
