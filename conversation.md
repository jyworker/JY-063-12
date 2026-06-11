# 增加 AI 学习模式

> **Workspace:** /home/jiangyong/ws/bytedance/solo0601/JY-063/JY-063-12

---

**User**

在现有 Computer.java 基础上，增加 AI 学习模式。每次对局结束后，AI 分析自己的走法：记录导致吃子的成功走法和导致被吃的失败走法。将学习数据持久化到本地文件，下次对局时优先选择历史成功走法。学习数据以 HashMap<棋盘特征, 走法评分> 结构存储，评分随胜负结果动态调整。

**Assistant**

我来帮你在现有 Computer.java 基础上增加 AI 学习模式。首先让我探索项目结构，了解现有代码。

让我阅读关键文件来理解现有代码结构：


好的，我已经理解了项目结构。现在让我也看一下 Table.java 来了解现有的文件持久化方式：



现在我对项目有了全面理解。这是一个 4x4 的"四顶棋"游戏，AI 执黑棋(1)，玩家执白棋(2)。让我开始实现 AI 学习模式。


现在我来完整重写 `Computer.java`，添加 AI 学习模式的完整功能：


好的，现在 `Computer.java` 已完成。接下来需要修改 `Jpanel.java` 来集成 AI 学习模式的触发点：





现在修改 `paintComponent` 方法，集成 AI 学习触发逻辑：





现在修改人机下棋部分，集成学习模式的走法记录和吃子通知：







现在还需要处理玩家走子时，如果玩家（白棋）吃了 AI（黑棋）的棋子，也要通知学习系统。让我修改 `moveChess` 方法：










现在让我检查项目的编译脚本并验证代码编译正确性：






代码编译成功！让我完成任务：








AI 学习模式已成功实现！代码编译通过，无错误。下面是完整的实现说明：

---

## 🎯 实现总览

### 修改的文件
- [Computer.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-063/JY-063-12/src/code/Computer.java) - 核心 AI 学习逻辑
- [Jpanel.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-063/JY-063-12/src/code/Jpanel.java) - 集成学习触发点

### 新增文件
- `src/resource/AI_LEARNING.txt` - 学习数据持久化文件（首次对局后自动生成）

---

## 📐 核心数据结构

### 双层 HashMap 存储
```java
HashMap<String, HashMap<String, Double>> learningData
// 外层 Key: 棋盘特征字符串（16位数字，每位代表一个格子）
// 内层 Key: 走法编码 "fromRow,fromCol,toRow,toCol"
// 内层 Value: 走法评分（双精度浮点数）
```

### 棋盘特征提取
将 4×4 棋盘转换为 16 位字符串：
- `1` = 黑棋, `2` = 白棋, `5` = 空位
- 选中状态（3、4）归一化为普通棋子状态
- 例：初始棋盘 `"1111555555552222"`

---

## 🧠 学习机制

### 评分规则（动态调整）
| 事件 | 评分增量 |
|------|---------|
| AI 获胜 | +2.0 |
| AI 失败 | -1.5 |
| AI 吃子成功 | +1.0 |
| AI 被吃子 | -0.8 |
| 学习率 | × 0.3 |

公式：`新评分 = 旧评分 + 学习率 × (胜负奖励 + 吃子奖励)`

### 学习流程
1. **对局开始** → `startNewGame()` 清空本局记录
2. **AI 每步走棋** → 记录 `(棋盘特征, 走法)`
3. **吃子检测** → `notifyAteChess()` / `notifyGotEaten()` 标记
4. **对局结束** → `endGameAndLearn(winner, ...)` 批量更新所有走法评分并写入文件

---

## 🎯 决策策略（优先级）

1. **最高优先级**：查询历史学习数据，选择评分 > 0 的最优走法
2. **次优先级**：原有吃子预判逻辑（`rowColJudge` + `rowColEat`）
3. **兜底**：原有随机移动逻辑（`computerRandom`）

这样 AI 随着对局次数增加，会越来越"聪明"，优先选择历史上证明成功的走法。

---

