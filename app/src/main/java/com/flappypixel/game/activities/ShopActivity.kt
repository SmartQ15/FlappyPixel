package com.flappypixel.game.activities

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.flappypixel.game.FlappyPixelApp
import com.flappypixel.game.R
import com.flappypixel.game.data.BirdData
import com.flappypixel.game.data.BirdShop
import com.flappypixel.game.utils.AssetManager
import com.flappypixel.game.utils.SoundManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ShopActivity : AppCompatActivity() {
    
    private lateinit var assetManager: AssetManager
    private lateinit var coinsText: TextView
    private lateinit var backButton: ImageButton
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: BirdAdapter
    
    private var currentCoins = 0
    private var selectedBirdId = 0
    private var unlockedBirds = setOf<Int>()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shop)
        
        assetManager = AssetManager(this)
        
        initViews()
        setupClickListeners()
        loadData()
    }
    
    private fun initViews() {
        coinsText = findViewById(R.id.coinsText)
        backButton = findViewById(R.id.backButton)
        recyclerView = findViewById(R.id.birdsRecyclerView)
        
        recyclerView.layoutManager = GridLayoutManager(this, 3)
    }
    
    private fun setupClickListeners() {
        backButton.setOnClickListener {
            FlappyPixelApp.sound.playSound(SoundManager.SoundType.BUTTON)
            finish()
            overridePendingTransition(R.anim.fade_in, R.anim.slide_down)
        }
    }
    
    private fun loadData() {
        lifecycleScope.launch {
            currentCoins = FlappyPixelApp.gameData.coinsFlow.first()
            selectedBirdId = FlappyPixelApp.gameData.selectedBirdFlow.first()
            unlockedBirds = FlappyPixelApp.gameData.getUnlockedBirds()
            
            runOnUiThread {
                coinsText.text = "💰 $currentCoins"
                setupAdapter()
            }
        }
    }
    
    private fun setupAdapter() {
        adapter = BirdAdapter(
            birds = BirdShop.birds,
            assetManager = assetManager,
            currentCoins = currentCoins,
            selectedBirdId = selectedBirdId,
            unlockedBirds = unlockedBirds,
            onBirdClick = { bird -> onBirdClicked(bird) }
        )
        recyclerView.adapter = adapter
    }
    
    private fun onBirdClicked(bird: BirdData) {
        lifecycleScope.launch {
            when {
                bird.id == selectedBirdId -> {
                    // Already selected
                    Toast.makeText(this@ShopActivity, "Already equipped!", Toast.LENGTH_SHORT).show()
                }
                bird.id in unlockedBirds -> {
                    // Select this bird
                    FlappyPixelApp.gameData.selectBird(bird.id)
                    selectedBirdId = bird.id
                    FlappyPixelApp.sound.playSound(SoundManager.SoundType.BUTTON)
                    Toast.makeText(this@ShopActivity, "${bird.name} equipped!", Toast.LENGTH_SHORT).show()
                    adapter.updateSelection(selectedBirdId)
                }
                currentCoins >= bird.price -> {
                    // Buy and select
                    FlappyPixelApp.gameData.spendCoins(bird.price)
                    FlappyPixelApp.gameData.unlockBird(bird.id)
                    FlappyPixelApp.gameData.selectBird(bird.id)
                    
                    currentCoins -= bird.price
                    selectedBirdId = bird.id
                    unlockedBirds = FlappyPixelApp.gameData.getUnlockedBirds()
                    
                    FlappyPixelApp.sound.playSound(SoundManager.SoundType.UNLOCK)
                    Toast.makeText(this@ShopActivity, "${bird.name} unlocked!", Toast.LENGTH_SHORT).show()
                    
                    runOnUiThread {
                        coinsText.text = "💰 $currentCoins"
                        adapter.updateData(currentCoins, selectedBirdId, unlockedBirds)
                    }
                }
                else -> {
                    // Not enough coins
                    FlappyPixelApp.sound.playSound(SoundManager.SoundType.HIT)
                    val needed = bird.price - currentCoins
                    Toast.makeText(this@ShopActivity, "Need $needed more coins!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        assetManager.clearCache()
    }
    
    // Adapter
    class BirdAdapter(
        private val birds: List<BirdData>,
        private val assetManager: AssetManager,
        private var currentCoins: Int,
        private var selectedBirdId: Int,
        private var unlockedBirds: Set<Int>,
        private val onBirdClick: (BirdData) -> Unit
    ) : RecyclerView.Adapter<BirdAdapter.BirdViewHolder>() {
        
        class BirdViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val container: View = view.findViewById(R.id.birdContainer)
            val birdImage: ImageView = view.findViewById(R.id.birdImage)
            val birdName: TextView = view.findViewById(R.id.birdName)
            val birdPrice: TextView = view.findViewById(R.id.birdPrice)
            val selectedBadge: View = view.findViewById(R.id.selectedBadge)
        }
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BirdViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_bird, parent, false)
            return BirdViewHolder(view)
        }
        
        override fun onBindViewHolder(holder: BirdViewHolder, position: Int) {
            val bird = birds[position]
            val isUnlocked = bird.id in unlockedBirds
            val isSelected = bird.id == selectedBirdId
            val canAfford = currentCoins >= bird.price
            
            // Bird preview
            val frames = assetManager.getBirdFrames(bird.id)
            if (frames.isNotEmpty()) {
                val scaled = Bitmap.createScaledBitmap(frames[1], frames[1].width * 2, frames[1].height * 2, false)
                holder.birdImage.setImageBitmap(scaled)
            }
            
            holder.birdName.text = bird.name
            
            when {
                isSelected -> {
                    holder.birdPrice.text = "✓ Equipped"
                    holder.birdPrice.setTextColor(Color.parseColor("#4CAF50"))
                    holder.selectedBadge.visibility = View.VISIBLE
                    holder.container.alpha = 1f
                }
                isUnlocked -> {
                    holder.birdPrice.text = "Tap to equip"
                    holder.birdPrice.setTextColor(Color.parseColor("#2196F3"))
                    holder.selectedBadge.visibility = View.GONE
                    holder.container.alpha = 1f
                }
                canAfford -> {
                    holder.birdPrice.text = "💰 ${bird.price}"
                    holder.birdPrice.setTextColor(Color.parseColor("#FFD700"))
                    holder.selectedBadge.visibility = View.GONE
                    holder.container.alpha = 1f
                }
                else -> {
                    holder.birdPrice.text = "💰 ${bird.price}"
                    holder.birdPrice.setTextColor(Color.parseColor("#888888"))
                    holder.selectedBadge.visibility = View.GONE
                    holder.container.alpha = 0.6f
                }
            }
            
            holder.container.setOnClickListener {
                onBirdClick(bird)
            }
        }
        
        override fun getItemCount() = birds.size
        
        fun updateSelection(newSelectedId: Int) {
            selectedBirdId = newSelectedId
            notifyDataSetChanged()
        }
        
        fun updateData(coins: Int, selected: Int, unlocked: Set<Int>) {
            currentCoins = coins
            selectedBirdId = selected
            unlockedBirds = unlocked
            notifyDataSetChanged()
        }
    }
}
