# Agent Note: Android 候选字按用户参考图放大

Status: implemented

## Problem

用户指出当前候选栏相对百度输入法截图字体偏小、词间距偏紧，要求调整。先前[字号设置入口](2026-11-11-android-candidate-font-controls.md)保留共享默认值与 12–32 范围；这次用户明确要求改变本机 Android 的呈现。

## Decision

Android 候选字的有效字号下限为 22 sp，旧的较小共享偏好在 Android 设置滑块与键盘缩略图上也显示有效值。候选按钮每侧至少留 16 dp，沿用现有候选宽度和行高测量。编码字号、按键字号和其他平台的共享偏好默认值不变。

## Alternatives considered

- **修改共享候选字号默认值**：能让所有平台一起变大，但用户只要求 Android，且会改变其他平台的手感。
- **覆盖用户已有字号为固定值**：实现更直接，却会让更大的既有设置失效；下限允许继续放大。

## Consequences

原来选择小于 22 sp 的 Android 用户也会看到 22 sp；候选之间占用更多横向空间，一屏可能少显示一项。Java 编译通过；实际视觉效果等待真机确认。
