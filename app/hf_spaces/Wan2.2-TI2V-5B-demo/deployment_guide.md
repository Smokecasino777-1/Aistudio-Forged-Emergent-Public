# Hugging Face Space Deployment Guide: Wan2.2-TI2V-5B Demo

This package contains the complete Hugging Face Space implementation for **Alibaba Wan2.2-TI2V-5B** (`Wan-AI/Wan2.2-TI2V-5B-Diffusers`).

## Quick Deployment Steps

### Option A: Via Hugging Face CLI
1. Login to your Hugging Face account:
   ```bash
   hf auth login
   ```
2. Create the Hugging Face Space:
   ```bash
   hf space create Wan2.2-TI2V-5B-Demo --sdk gradio --hardware zerogpu
   ```
3. Navigate to this directory and push:
   ```bash
   cd /app/hf_spaces/Wan2.2-TI2V-5B-demo
   git init
   git remote add origin https://huggingface.co/spaces/YOUR_HF_USERNAME/Wan2.2-TI2V-5B-Demo
   git add .
   git commit -m "Deploy Wan2.2-TI2V-5B Text & Image-to-Video Demo Space"
   git push -u origin main
   ```

### Option B: Direct Hugging Face Web Console Upload
1. Open [huggingface.co/new-space](https://huggingface.co/new-space)
2. Enter Space Name: `Wan2.2-TI2V-5B-Demo`
3. Select SDK: `Gradio`
4. Select Hardware: `ZeroGPU` (or `A10G Small`)
5. Upload `README.md`, `app.py`, and `requirements.txt` from this directory.

## Integration in AiForge Android App
In the **Admin Zone (`jraycwalker@gmail.com`)**:
1. Open **Admin Zone** -> **Hugging Face Deployment Console**.
2. Set **HF Space URL** to: `https://huggingface.co/spaces/YOUR_HF_USERNAME/Wan2.2-TI2V-5B-Demo`
3. Set **HF Inference Endpoint** to: `https://api-inference.huggingface.co/models/Wan-AI/Wan2.2-TI2V-5B-Diffusers`
4. Tap **CONNECT & SYNC HF SPACE** to enable zero-redeploy customer video routing!
