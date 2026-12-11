/**
 * Supabase Edge Function (TypeScript - Deno)
 * Name: aiforge-fal-router
 * Description: Securely routes image generation requests to fal.ai, checks user credit balances, 
 * and executes Postgres RPC deduction to prevent double-billing race conditions.
 * Returns 402 Payment Required if credits are exhausted.
 */

import { serve } from "https://deno.land/std@0.168.0/http/server.ts"
import { createClient } from "https://esm.sh/@supabase/supabase-js@2"

const corsHeaders = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type',
}

serve(async (req) => {
  if (req.method === 'OPTIONS') {
    return new Response('ok', { headers: corsHeaders })
  }

  try {
    const supabaseClient = createClient(
      Deno.env.get('SUPABASE_URL') ?? '',
      Deno.env.get('SUPABASE_ANON_KEY') ?? '',
      { global: { headers: { Authorization: req.headers.get('Authorization')! } } }
    )

    // Get authenticated user
    const { data: { user }, error: userError } = await supabaseClient.auth.getUser()
    if (userError || !user) {
      return new Response(JSON.stringify({ error: 'Unauthorized' }), {
        status: 401,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      })
    }

    const { prompt, model, aspect_ratio, cost = 5 } = await req.json()

    // 1. Check user credit balance in profiles table
    const { data: profile, error: profileError } = await supabaseClient
      .from('profiles')
      .ких('credits, subscription_tier')
      .eq('id', user.id)
      .single()

    if (profileError || !profile || profile.credits < cost) {
      return new Response(JSON.stringify({ error: 'Payment Required: Insufficient credits', required: cost, current: profile?.credits ?? 0 }), {
        status: 402,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      })
    }

    // 2. Deduct credits atomically via Supabase Postgres RPC
    const { error: rpcError } = await supabaseClient.rpc('deduct_user_credits', {
      user_id: user.id,
      amount: cost
    })

    if (rpcError) {
      return new Response(JSON.stringify({ error: 'Failed to process credit deduction', details: rpcError.message }), {
        status: 500,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      })
    }

    // 3. Invoke fal.ai API securely using Deno.env.get('FAL_KEY')
    const falApiKey = Deno.env.get('FAL_KEY')
    const falModelEndpoint = model || 'fal-ai/flux/dev'

    const falResponse = await fetch(`https://fal.run/${falModelEndpoint}`, {
      method: 'POST',
      headers: {
        'Authorization': `Key ${falApiKey}`,
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        prompt: prompt,
        image_size: aspect_ratio === '16:9' ? 'landscape_16_9' : aspect_ratio === '9:16' ? 'portrait_16_9' : 'square',
        num_inference_steps: 28,
        guidance_scale: 3.5
      })
    })

    if (!falResponse.ok) {
      // Refund credits if fal.ai generation failed
      await supabaseClient.rpc('refund_user_credits', { user_id: user.id, amount: cost })
      const errText = await falResponse.text()
      return new Response(JSON.stringify({ error: 'Fal.ai generation failed', details: errText }), {
        status: 502,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      })
    }

    const falData = await falResponse.json()
    const imageUrl = falData.images?.[0]?.url || falData.image?.url

    return new Response(JSON.stringify({ image_url: imageUrl, remaining_credits: profile.credits - cost }), {
      status: 200,
      headers: { ...corsHeaders, 'Content-Type': 'application/json' },
    })

  } catch (error) {
    return new Response(JSON.stringify({ error: error.message }), {
      status: 500,
      headers: { ...corsHeaders, 'Content-Type': 'application/json' },
    })
  }
})
