---
title: Wan2.2-TI2V-5B Text & Image-to-Video Generator
emoji: 🎬
colorFrom: purple
colorTo: blue
sdk: gradio
sdk_version: 5.16.0
app_file: app.py
pinned: false
license: apache-2.0
short_description: Alibaba Wan2.2 5B Text and Image-to-Video Generator with Diffusers & ZeroGPU
tags:
  - text-to-video
  - image-to-video
  - wan-ai
  - wan2.2
  - diffusers
---

# Wan2.2-TI2V-5B Text & Image-to-Video Generator

This Hugging Face Space hosts a live demo for **Alibaba Wan2.2-TI2V-5B** (`Wan-AI/Wan2.2-TI2V-5B-Diffusers`), capable of high-definition 720p/480p video generation from text prompts and optional reference images.

## Features
- **Text-to-Video (T2V)**: Generate cinematic 60 FPS video clips from descriptive prompts.
- **Image-to-Video (I2V)**: Animate any input image with natural camera motion and physical dynamics.
- **ZeroGPU Acceleration**: Powered by `@spaces.GPU` for rapid inference on Hugging Face Spaces.
- **Custom Parameters**: Control resolution (704x1280, 480x832), frame length (9 to 81 frames), guidance scale, and random seeds.

## Deployment Instructions
1. Login to Hugging Face CLI:
   ```bash
   hf auth login
   ```
2. Create a new Space on Hugging Face:
   ```bash
   hf space create Wan2.2-TI2V-5B-Demo --sdk gradio
   ```
3. Push this repository to your Space:
   ```bash
   git init
   git remote add origin https://huggingface.co/spaces/YOUR_USERNAME/Wan2.2-TI2V-5B-Demo
   git add .
   git commit -m "Deploy Wan2.2-TI2V-5B Gradio Demo Space"
   git push -u origin main
   ```
