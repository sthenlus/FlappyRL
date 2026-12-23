import json

import torch
from stable_baselines3 import DQN

from env_flappy import FlappyBirdEnv


def main():
    import sys
    
    # Komut satırından model adını al, yoksa varsayılan kullan
    if len(sys.argv) > 1:
        model_path = sys.argv[1]
    else:
        # Varsayılan: çoklu boru modeli
        model_path = "flappy_dqn_model_multi_pipe"
    
    print(f"Model yükleniyor: {model_path} ...")
    model = DQN.load(model_path)

    policy = model.policy
    q_net = policy.q_net
    print("q_net yapısı:\n", q_net)

    # 3 Linear layer bekliyoruz: 4->64, 64->64, 64->2
    linear_layers = [m for m in q_net.modules() if isinstance(m, torch.nn.Linear)]
    if len(linear_layers) != 3:
        raise RuntimeError(f"Beklenen 3 Linear layer, bulundu: {len(linear_layers)}")

    l1, l2, l3 = linear_layers

    w1 = l1.weight.detach().cpu().numpy().tolist()  # [64, 4]
    b1 = l1.bias.detach().cpu().numpy().tolist()    # [64]

    w2 = l2.weight.detach().cpu().numpy().tolist()  # [64, 64]
    b2 = l2.bias.detach().cpu().numpy().tolist()    # [64]

    w3 = l3.weight.detach().cpu().numpy().tolist()  # [2, 64]
    b3 = l3.bias.detach().cpu().numpy().tolist()    # [2]

    export = {
        "input_size": l1.in_features,
        "hidden1_size": l1.out_features,
        "hidden2_size": l2.out_features,
        "output_size": l3.out_features,
        "w1": w1,
        "b1": b1,
        "w2": w2,
        "b2": b2,
        "w3": w3,
        "b3": b3,
    }

    # Android assets klasörüne direkt yaz
    # Model adına göre dosya adını belirle
    if "multi_pipe" in model_path:
        out_filename = "export_flappy_weights_multi_pipe.json"
    elif "flappy_dqn_model" in model_path:
        out_filename = "export_flappy_weights.json"  # Eski model için
    else:
        # Özel model adı için
        model_name = model_path.replace("flappy_dqn_model_", "").replace("flappy_dqn_model", "default")
        out_filename = f"export_flappy_weights_{model_name}.json"
    
    out_path = f"../src/main/assets/{out_filename}"
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump(export, f, indent=2)  # Okunabilirlik için indent

    print(f"Ağırlıklar JSON olarak kaydedildi: {out_path}")
    print(f"Android assets klasörüne yazıldı - direkt kullanılabilir!")
    print(f"Kullanım: PythonDQN.loadFromAssets(context, \"{out_filename}\")")
    print(
        "input_size=", export["input_size"],
        "hidden1_size=", export["hidden1_size"],
        "hidden2_size=", export["hidden2_size"],
        "output_size=", export["output_size"],
    )


if __name__ == "__main__":
    main()