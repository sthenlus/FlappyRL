import math
import random
from typing import Optional, Tuple, List
from dataclasses import dataclass

import gymnasium as gym
from gymnasium import spaces
import numpy as np


@dataclass
class PipeData:
    """Boru veri yapısı"""
    x: float
    gap_y: float  # boşluğun merkezi
    passed: bool = False


class FlappyBirdEnv(gym.Env):
    """Çoklu boru sistemi ile geliştirilmiş Flappy Bird ortamı.

    - Observation (4 boyut):
        [
            bird_y_norm,        # [0, 1]
            bird_vel_norm,      # [-1, 1]
            pipe_dx_norm,       # [0, 1]
            gap_dy_norm,        # [-1, 1]
        ]

    - Actions (Discrete 2):
        0 = hiçbir şey yapma
        1 = zıpla
    """

    metadata = {"render.modes": ["human"]}

    def __init__(self):
        super().__init__()

        # Fizik parametreleri (Kotlin GameEngine ile uyumlu)
        self.screen_w = 288
        self.screen_h = 512
        self.ground_y = self.screen_h - 80

        self.gravity = 0.6
        self.jump_vel = -9.0
        self.max_fall_speed = 10.0

        self.pipe_speed = 2.5  # Azaltıldı: modelin ayak uydurması için
        self.pipe_gap = 180  # Artırıldı: daha kolay geçiş için
        self.pipe_width = 52
        self.pipe_min_y = 60
        self.pipe_max_y = self.ground_y - self.pipe_gap - 60

        # Çoklu boru sistemi
        self.max_pipes_on_screen = 3
        self.pipe_spacing = 700  # Artırıldı: daha smooth geçiş için
        self.pipe_list: List[PipeData] = []

        self.bird_x = 60
        self.bird_radius = 12

        # Gym spaces
        self.action_space = spaces.Discrete(2)
        self.observation_space = spaces.Box(
            low=np.array([0.0, -1.0, 0.0, -1.0], dtype=np.float32),
            high=np.array([1.0, 1.0, 1.0, 1.0], dtype=np.float32),
            dtype=np.float32,
        )

        # Durum değişkenleri
        self.bird_y: float = 0.0
        self.bird_vel: float = 0.0
        self.score: int = 0

    # ---------------------- Yardımcılar ----------------------
    def _spawn_pipe(self):
        """Yeni boru spawn et (çoklu boru sistemi için)"""
        if len(self.pipe_list) == 0:
            # İlk boru
            spawn_x = self.screen_w + 40
            # İlk boru: ekran merkezine yakın
            center_y = self.screen_h / 2
            gap_y = center_y + random.uniform(-60, 60)  # ±60 piksel varyasyon
        else:
            # Son borudan pipe_spacing kadar uzakta
            last_pipe = self.pipe_list[-1]
            spawn_x = last_pipe.x + self.pipe_spacing
            # Sonraki borular: daha az smooth, daha rastgele
            last_gap_y = last_pipe.gap_y
            # %40 ihtimalle tamamen rastgele pozisyon (smooth değil)
            if random.random() < 0.4:
                # Tamamen rastgele pozisyon
                gap_y = random.uniform(
                    self.pipe_min_y + self.pipe_gap / 2,
                    self.pipe_max_y + self.pipe_gap / 2
                )
            else:
                # Önceki boruya göre ama daha geniş aralıkta (±150 piksel)
                random_offset = random.uniform(-150, 150)
                gap_y = max(
                    self.pipe_min_y + self.pipe_gap / 2,
                    min(self.pipe_max_y + self.pipe_gap / 2, last_gap_y + random_offset)
                )
        
        self.pipe_list.append(PipeData(x=spawn_x, gap_y=gap_y, passed=False))

    def _get_obs(self) -> np.ndarray:
        # Normalizasyon
        bird_y_norm = np.clip(self.bird_y / self.screen_h, 0.0, 1.0)
        bird_vel_norm = np.clip(self.bird_vel / self.max_fall_speed, -1.0, 1.0)

        # En yakın boruyu bul (henüz geçilmemiş)
        nearest_pipe = None
        bird_r = self.bird_radius
        
        # Önce kuşun içinde olduğu boruyu bul
        current_pipe = None
        for pipe in self.pipe_list:
            if (self.bird_x - bird_r < pipe.x + self.pipe_width and 
                self.bird_x + bird_r > pipe.x):
                current_pipe = pipe
                break
        
        # Eğer kuş bir borunun içindeyse, o boruya bak
        # Değilse, en yakın gelecek boruya bak
        if current_pipe is not None:
            nearest_pipe = current_pipe
        else:
            # Henüz geçilmemiş boruları filtrele
            future_pipes = [
                p for p in self.pipe_list 
                if self.bird_x - bird_r < p.x + self.pipe_width
            ]
            if future_pipes:
                nearest_pipe = min(future_pipes, key=lambda p: p.x - self.bird_x)

        if nearest_pipe is not None:
            dx = (nearest_pipe.x - self.bird_x) / self.screen_w
            dx_norm = np.clip(dx, 0.0, 1.0)
            
            dy = (nearest_pipe.gap_y - self.bird_y) / (self.screen_h / 2)
            dy_norm = np.clip(dy, -1.0, 1.0)
        else:
            # Boru yoksa güvenli default değerler
            dx_norm = 1.0  # Uzakta
            dy_norm = 0.0  # Merkezde

        return np.array([bird_y_norm, bird_vel_norm, dx_norm, dy_norm], dtype=np.float32)

    def _check_collision(self) -> bool:
        # Yer veya tavan - kuşun radius'unu hesaba kat
        bird_r = self.bird_radius
        if self.bird_y - bird_r <= 0 or self.bird_y + bird_r >= self.ground_y:
            return True

        # Tüm borularla çarpışma kontrolü
        for pipe in self.pipe_list:
            gap_top = pipe.gap_y - self.pipe_gap / 2
            gap_bottom = pipe.gap_y + self.pipe_gap / 2
            
            # Kuş boruyla yatay olarak çakışıyor mu?
            if (self.bird_x + bird_r > pipe.x and 
                self.bird_x - bird_r < pipe.x + self.pipe_width):
                # Kuşun üst veya alt kenarı gap dışındaysa çarpışma
                if (self.bird_y - bird_r < gap_top or 
                    self.bird_y + bird_r > gap_bottom):
                    return True
        return False

    # ---------------------- Gym API ----------------------
    def reset(self, *, seed: Optional[int] = None, options: Optional[dict] = None):
        super().reset(seed=seed)

        self.bird_y = self.screen_h / 2
        self.bird_vel = 0.0
        self.score = 0
        self.pipe_list.clear()

        # İlk boruyu spawn et
        self._spawn_pipe()

        obs = self._get_obs()
        return obs, {}

    def step(self, action: int) -> Tuple[np.ndarray, float, bool, bool, dict]:
        # Action
        if action == 1:
            self.bird_vel = self.jump_vel

        # Fizik
        self.bird_vel += self.gravity
        self.bird_vel = max(-10.0, min(self.bird_vel, self.max_fall_speed))
        self.bird_y += self.bird_vel

        # Tüm boruları hareket ettir
        for pipe in self.pipe_list:
            pipe.x -= self.pipe_speed

        # Skor ve pipe geçme kontrolü
        reward = 0.01  # küçük survival reward
        for pipe in self.pipe_list:
            if not pipe.passed and pipe.x + self.pipe_width < self.bird_x:
                pipe.passed = True
                self.score += 1
                reward += 1.0  # Boru geçme reward'u

        # Ekrandan çıkan boruları kaldır
        self.pipe_list = [
            p for p in self.pipe_list 
            if p.x + self.pipe_width >= -50  # Biraz tolerans ile
        ]

        # Ekranda yeterli boru yoksa yeni boru spawn et
        pipes_on_screen = sum(1 for p in self.pipe_list if p.x + self.pipe_width > 0)
        if pipes_on_screen < self.max_pipes_on_screen:
            self._spawn_pipe()

        done = self._check_collision()
        if done:
            reward = -1.0

        obs = self._get_obs()
        info = {"score": self.score}
        terminated = done
        truncated = False
        return obs, reward, terminated, truncated, info

    def render(self):
        # Headless kullanım için gerek yok; istersen ileride pygame ile ekleyebiliriz.
        pass

    def close(self):
        pass


if __name__ == "__main__":
    env = FlappyBirdEnv()
    obs, _ = env.reset()
    print("Initial obs:", obs)
    for _ in range(10):
        a = env.action_space.sample()
        obs, r, done, trunc, info = env.step(a)
        print("a=", a, "obs=", obs, "r=", r, "done=", done, "score=", info["score"])
        if done:
            obs, _ = env.reset()