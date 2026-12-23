import os

import gymnasium as gym
from stable_baselines3 import DQN
from stable_baselines3.common.vec_env import DummyVecEnv

from env_flappy import FlappyBirdEnv


def make_env():
    return FlappyBirdEnv()


def main():
    log_dir = "./logs_flappy"
    os.makedirs(log_dir, exist_ok=True)

    env = DummyVecEnv([make_env])

    model = DQN(
        "MlpPolicy",
        env,
        learning_rate=1e-4,
        buffer_size=100_000,  # Çoklu boru için daha büyük buffer
        learning_starts=2_000,  # Daha fazla warmup
        batch_size=64,
        gamma=0.99,
        train_freq=4,
        target_update_interval=1_000,
        exploration_fraction=0.3,  # Daha fazla exploration (çoklu boru için)
        exploration_final_eps=0.05,
        verbose=1,
        tensorboard_log=log_dir,
    )

    # Çoklu boru sistemi için daha fazla eğitim gerekebilir
    # 500k timestep ile başla, gerekirse artır
    total_timesteps = 500_000
    print(f"Eğitim başlıyor: {total_timesteps} timestep...")
    model.learn(total_timesteps=total_timesteps)

    # Çoklu boru sistemi için farklı model adı
    model_path = "flappy_dqn_model_multi_pipe"
    model.save(model_path)
    print(f"Model kaydedildi: {model_path}")
    print(f"Not: Eski model 'flappy_dqn_model' adıyla korunmuştur.")

    # Kısa bir değerlendirme
    print("\n=== Model Değerlendirmesi ===")
    eval_env = FlappyBirdEnv()
    episodes = 20  # Daha fazla episode test et
    scores = []
    for ep in range(episodes):
        obs, _ = eval_env.reset()
        done = False
        trunc = False
        total_reward = 0.0
        while not (done or trunc):
            action, _ = model.predict(obs, deterministic=True)
            obs, reward, done, trunc, info = eval_env.step(int(action))
            total_reward += reward
        scores.append(info['score'])
        print(f"Eval ep {ep+1}: score={info['score']} total_reward={total_reward:.2f}")
    
    print(f"\n=== Özet ===")
    print(f"Ortalama skor: {sum(scores) / len(scores):.2f}")
    print(f"En iyi skor: {max(scores)}")
    print(f"En kötü skor: {min(scores)}")


if __name__ == "__main__":
    main()
