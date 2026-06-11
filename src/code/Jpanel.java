package code;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class Jpanel extends JPanel implements MouseListener {
    /**图片路径*/
    String path = System.getProperty("user.dir") + File.separator + "src" + File.separator + "resource" + File.separator;

    //创建人机模式标志位
    static Boolean computer = false;        //默认非人机
    int click[] = new int[2];       //存放人机获取的点击行列值
    boolean learningInitialized = false;
    int lastBlackEat = 0;
    int lastWhiteEat = 0;

    //创建记录棋子的数据
    int clickrow = -1;      //创建当前点击的行，默认-1
    int clickcol = -1;      //创建当前点击的列，默认-1
    int[][] chessMap = {{1, 1, 1, 1}, {5, 5, 5, 5}, {5, 5, 5, 5}, {2, 2, 2, 2}};       //定义棋子地图文件（1黑棋子 3黑棋子选中 2白棋子 4白棋子选中 5没有棋子）

    //创建图片以及棋子
    BufferedImage background = null;        //创建背景图变量
    BufferedImage chessboard = null;      //创建棋盘图变量
    Chess chess = new Chess();      //创建棋子实例化对象
    String steps = null;        //创建步数
    Button backButton = new Button(400, 580, 182, 52, "backbutton.png", "backbuttondown.png");        //创建返回按钮实例对象
    Button cancelButton = new Button(100, 580, 182, 52, "cancelbutton.png", "cancelbuttondown.png");      //创建悔棋按钮实例对象

    public Jpanel() {

        //设置布局
        setLayout(null);
        setBounds(0, 0, 965, 755);

        //为面板加入鼠标监听器
        addMouseListener(this);

        //添加按钮
        backButton.setVisible(false);
        cancelButton.setVisible(false);
        add(cancelButton);
        add(backButton);

        //获取图片
        try {
            background = ImageIO.read(new File(path + "image/background.png"));       //获取游戏背景图片
            chessboard = ImageIO.read(new File(path + "image/chessboard.png"));        //获取棋盘图片
        } catch (IOException e) {
            e.printStackTrace();
            System.out.println("图片未找到");
        }

        //按钮点击事件
        cancelButton.addActionListener(new ActionListener() {       // 悔棋按钮
            @Override
            public void actionPerformed(ActionEvent e) {
                if(BackChess.backChessJudge(chessMap)){
                    chess.downChesser =  !chess.downChesser;      //若悔棋，则改变下棋方
                    chess.removeSelected(chessMap);     //清空选中
                    chess.step--;       //步数减一
                }
                repaint();
                Sound.buttonDown();     //按钮音效
            }
        });

        backButton.addActionListener(new ActionListener() {     //返回按钮
            @Override
            public void actionPerformed(ActionEvent e) {
                Sound.buttonDown();     //按钮音效
                setVisible(false);      //隐藏对战面板
                FirstJpanel.jpanelSwitch = false;       //返回首页
                FirstJpanel.musicSwitch = true;     //切换音乐
            }
        });
    }
int count = 0;

    //绘制
    @Override
    public void paintComponent(Graphics g) {
        count++;

        //绘制基本背景图
        g.drawImage(background, 0, 0, null);      //绘制背景图
        g.drawImage(chessboard, 360, 68, null);      //绘制棋盘
        g.drawImage(chess.downChesserTitle, 0, 30, 213, 130, null);       //绘制下棋方标题

        //绘制下棋方
        if (chess.downChesser) {
            g.drawImage(chess.blacker, 50, 160, 150, 75, null);      //绘制黑棋下棋方
        } else {
            g.drawImage(chess.whiteer, 50, 160, 150, 75, null);      //绘制白棋下棋方
        }

        //绘制棋子
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                switch (chessMap[row][col]) {
                    case 1:
                        g.drawImage(chess.piece0, 480 + (col * 90), 190 + (row * 90), this);
                        break;     //绘制黑棋子
                    case 3:
                        g.drawImage(chess.piece01, 480 + (col * 90), 190 + (row * 90), this);
                        break;     //绘制黑棋子选中
                    case 2:
                        g.drawImage(chess.piece1, 480 + (col * 90), 190 + (row * 90), this);
                        break;     //绘制白棋子
                    case 4:
                        g.drawImage(chess.piece11, 480 + (col * 90), 190 + (row * 90), this);
                        break;     //绘制白棋子选中
                }
            }
        }

        //游戏结束
        if (chess.winLose() == 1 || chess.winLose() == 2) {
            if (computer && learningInitialized) {
                Computer.endGameAndLearn(chess.winLose(), chess.blackEat, chess.whiteEat);
                learningInitialized = false;
            }
            //更新排行榜数据
            Table.addDate(chess.step);
            Table.writeDate();

            g.drawImage(background, 0, 0, null);      //绘制背景图
            g.drawImage(chess.winerTitle, 350, 30, null);       //绘制获胜方标题
            if (chess.winLose() == 1) {
                g.drawImage(chess.blacker, 370, 200, 150, 75, null);      //绘制黑棋下棋方
            } else {
                g.drawImage(chess.whiteer, 370, 200, 150, 75, null);      //绘制白棋下棋方
            }

            //按钮显示控制
            backButton.setVisible(true);        //返回按钮
            cancelButton.setVisible(false);     //悔棋按钮

            //游戏结束后，绘制步数
            Font f = new Font("楷体", 3, 40);
            g.setFont(f);
            g.drawString(steps, 370, 350);
        } else {

            //游戏内，绘制步数
            Font f = new Font("楷体", 3, 40);
            g.setFont(f);
            steps = "步数：" + chess.step;
            g.drawString(steps, 0, 300);
        }

        //按钮重新获取焦点
        cancelButton.requestFocus();
        backButton.requestFocus();

        //人机下棋
        if(computer && chess.downChesser){
            if (!learningInitialized) {
                Computer.startNewGame(chess.blackEat, chess.whiteEat);
                lastBlackEat = chess.blackEat;
                lastWhiteEat = chess.whiteEat;
                learningInitialized = true;
            }

            Computer.xx = 0;
            Computer.yy = 0;
            System.out.println("开始调用人机吃子预判");

            int blackEatBeforeMove = chess.blackEat;
            int whiteEatBeforeMove = chess.whiteEat;

            click = Computer.computerPlayer(chessMap);

            chess.reNowClick(click[0], click[1], chessMap);
            chess.eatChess(chessMap);

            if (chess.blackEat > blackEatBeforeMove) {
                Computer.notifyAteChess();
            }
            if (chess.whiteEat > whiteEatBeforeMove) {
                Computer.notifyGotEaten();
            }

            chess.downChesser = false;
            repaint();
        }
    }

    //显示悔棋按钮
    public void button() {
        cancelButton.setVisible(true);
    }

    //  鼠标点击棋子
    public void mouseClicked(MouseEvent e) {
        if(computer){       //人机模式
            if(!chess.downChesser){
                moveChess(e);        //白棋用人操控
            }
        }else{      //非人机模式
            moveChess(e);
        }

    }

    //点击棋子判断
    public void moveChess(MouseEvent e){
    if (e.getX() >= 480 && e.getX() <= 840 && e.getY() >= 190 && e.getY() <= 550) {        //判断是否在棋盘内点击

        //获取点击所在行列
        clickrow = (e.getY() - 190) / 90;       //确定点击的Y(行)
        clickcol = (e.getX() - 480) / 90;     //确定点击的X(列)

        //进行判断，是否选中、移动棋子。只有点击下棋方的棋子或空位，才进行
        if ((chess.downChesser && chessMap[clickrow][clickcol] == 1) || (!chess.downChesser && chessMap[clickrow][clickcol] == 2) || chessMap[clickrow][clickcol] == 5) {
            int whiteEatBefore = chess.whiteEat;
            chess.selectChess(chessMap, clickrow, clickcol);     //更改棋子选中状态
            chess.reBeforeClick();        //更新上一次点击的位置
            chess.reNowClick(clickrow, clickcol, chessMap);       //更新本次点击的位置
            chess.chessMove(chessMap);    //判断棋子是否需要移动

            if (computer && chess.whiteEat > whiteEatBefore) {
                Computer.notifyGotEaten();
            }

            repaint();      //棋子移动后，重新绘制
        }
    }
    }

    public void mousePressed(MouseEvent e) {

    }

    public void mouseReleased(MouseEvent e) {

    }

    public void mouseEntered(MouseEvent e) {

    }

    public void mouseExited(MouseEvent e) {

    }
}
