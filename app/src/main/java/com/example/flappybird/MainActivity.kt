package com.example.flappybird

import android.os.Bundle
import android.content.Context
import androidx.compose.ui.platform.LocalContext //สำหรับดึงข้อมูลในเครื่อง
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random
import com.example.flappybird.ui.theme.FlappyBirdTheme

data class PipeData(var x: Float, val gapY: Float, val gapSize: Float)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FlappyBirdFullGame()
        }
    }
}

@Composable
fun FlappyBirdFullGame() {
    // 1.ดึง Context และ SharedPreferences เพื่อใช้บันทึกข้อมูล
    val context = LocalContext.current
    val sharedPreferences = remember {
        context.getSharedPreferences("flappy_game_prefs", Context.MODE_PRIVATE)
    }

    // --- ตั้งค่าตัวแปรของเกม ---
    val birdSize = 50.dp
    val birdX = 50.dp
    val pipeWidth = 60.dp
    val gravity = 1.0f
    val jumpStrength = -13f
    val pipeSpeed = 5f

    // --- State ต่างๆ ---
    var birdY by remember { mutableStateOf(0f) }
    var velocity by remember { mutableStateOf(0f) }
    var gameState by remember { mutableStateOf("START") }
    var score by remember { mutableStateOf(0) }

    // 2. (ใหม่) ตัวแปร High Score (โหลดค่าเริ่มต้นจากเครื่อง ถ้าไม่มีจะเป็น 0)
    var highScore by remember {
        mutableStateOf(sharedPreferences.getInt("high_score", 0))
    }

    val pipes = remember { mutableStateListOf<PipeData>() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenHeight = maxHeight.value
        val screenWidth = maxWidth.value

        LaunchedEffect(gameState) {
            while (gameState == "PLAYING") {
                delay(16)

                // ฟิสิกส์นก
                velocity += gravity
                birdY += velocity

                // จัดการท่อ
                pipes.forEach { it.x -= pipeSpeed }

                if (pipes.isNotEmpty() && pipes.first().x < -100) {
                    pipes.removeAt(0)
                    score++
                }

                if (pipes.isEmpty() || pipes.last().x < screenWidth - 250) {
                    val gapSize = 150f
                    val minGapY = 100f
                    val maxGapY = screenHeight - 100f - gapSize
                    val randomGapY = Random.nextFloat() * (maxGapY - minGapY) + minGapY
                    pipes.add(PipeData(x = screenWidth + 100, gapY = randomGapY, gapSize = gapSize))
                }

                // --- ตรวจสอบการชน (Collision) แบบปรับปรุง (Hitbox Margin) ---
                val hitboxMargin = 10f // บีบ Hitbox เข้ามา 10px ให้นกตายยากขึ้น

                // คำนวณ Hitbox จริง
                val birdTop = birdY + (screenHeight / 2) - (birdSize.value / 2) + hitboxMargin
                val birdBottom = birdY + (screenHeight / 2) + (birdSize.value / 2) - hitboxMargin

                // นกบินชนเพดานหรือพื้น
                if (birdTop < 0 || birdBottom > screenHeight) {
                    gameState = "GAMEOVER"
                }

                pipes.forEach { pipe ->
                    // เพิ่ม Margin ให้ท่อนิดนึงด้วยก็ได้เพื่อให้ผ่านง่ายขึ้น (optional)
                    val pipeLeft = pipe.x
                    val pipeRight = pipe.x + pipeWidth.value

                    // เช็คแกน X
                    // ปรับ hitboxMargin ด้านข้างด้วย
                    val birdLeft = birdX.value + hitboxMargin
                    val birdRight = birdX.value + birdSize.value - hitboxMargin

                    if (birdRight > pipeLeft && birdLeft < pipeRight) {
                        // เช็คแกน Y (ชนท่อบน หรือ ชนท่อล่าง)
                        if (birdTop < pipe.gapY || birdBottom > pipe.gapY + pipe.gapSize) {
                            gameState = "GAMEOVER"
                        }
                    }
                }

                // 3. (ใหม่) ถ้าจบเกม ให้เช็คและบันทึก High Score ทันที
                if (gameState == "GAMEOVER") {
                    if (score > highScore) {
                        highScore = score
                        // บันทึกลงเครื่อง
                        sharedPreferences.edit().putInt("high_score", highScore).apply()
                    }
                }
            }
        }

        // --- UI Display ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF87CEEB))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (gameState == "START") {
                        gameState = "PLAYING"
                        velocity = jumpStrength
                    } else if (gameState == "PLAYING") {
                        velocity = jumpStrength
                    }
                }
        ) {
            // วาดท่อ
            pipes.forEach { pipe ->
                Box(modifier = Modifier
                    .offset(x = pipe.x.dp, y = 0.dp)
                    .width(pipeWidth)
                    .height(pipe.gapY.dp)
                    .background(Color.Green))
                Box(modifier = Modifier
                    .offset(x = pipe.x.dp, y = (pipe.gapY + pipe.gapSize).dp)
                    .width(pipeWidth)
                    .fillMaxHeight()
                    .background(Color.Green))
            }

            // วาดนก
            Image(
                painter = painterResource(id = R.drawable.screenshot_2025_12_18_234912_removebg_preview),
                contentDescription = "Bird",
                modifier = Modifier
                    .offset(x = birdX, y = birdY.dp)
                    .size(birdSize)
                    .align(Alignment.CenterStart),
                contentScale = ContentScale.Fit
            )

            // แสดงคะแนนปัจจุบัน
            Text(
                text = "Score: $score",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 50.dp)
            )

            // 4. (ใหม่) แสดง High Score ที่มุมจอ (หรือตำแหน่งอื่นตามชอบ)
            Text(
                text = "High Score: $highScore",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Yellow, // ใช้สีเหลืองให้เด่น
                modifier = Modifier
                    .align(Alignment.TopEnd) // ไว้มุมขวาบน
                    .padding(top = 20.dp, end = 20.dp)
            )

            // หน้าจอ Game Over / Start
            if (gameState != "PLAYING") {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (gameState == "START") "TAP TO START" else "GAME OVER",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Red
                    )

                    // (ใหม่) โชว์ High Score ตอนจบเกมด้วยเพื่อให้เห็นชัดๆ
                    if (gameState == "GAMEOVER") {
                        Text(
                            text = "Best Score: $highScore",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Button(onClick = {
                            birdY = 0f
                            velocity = 0f
                            score = 0
                            pipes.clear()
                            gameState = "START"
                        }) {
                            Text("RESTART")
                        }
                    }
                }
            }
        }
    }
}

